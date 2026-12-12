// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A lure block's frames; the bottom block of a stack also does the calling (owner, 2026-12-12). The stack's frames are
 * grouped by item: each group calls the animals its item stands for, from 8 blocks per frame (a chunk across) (up to {@link #MAX_RANGE}).
 * Every {@link #PERIOD} ticks the next group in turn calls one animal, the furthest in range (grown ones for a lure two
 * or more high, young ones for one block), to walk here. One that makes no headway is skipped for a while.
 */
public class LureBlockEntity extends BlockEntity implements Frames.Holder {
	public static final int RANGE_PER_FRAME = 8; // half a chunk each way: one frame covers a chunk (owner)
	public static final int MAX_RANGE = 32; // four frames: the strongest lure (owner)
	/** A lit redstone torch on the head doubles every frame's reach (owner, 2026-12-12). */
	public static final int BOOST = 2;
	public static final int MAX_HEIGHT = 4;
	public static final int PERIOD = 600; // 30 s between calls
	private static final int ARRIVED = 3;
	private static final int PATIENCE = 400; // 20 s to make headway
	private static final int GIVE_UP_FOR = 6000; // 5 min

	private final Frames frames = new Frames();
	private UUID called;
	private long calledAt, nextCall;
	private double bestDist;
	private int turn;
	private final Map<UUID, Long> givenUp = new HashMap<>();

	public LureBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.LURE, pos, state);
	}

	@Override
	public Frames frames() {
		return frames;
	}

	@Override
	public boolean canFrame(BlockState state, Direction face) {
		return face.getAxis().isHorizontal() && state.getValue(LureBlock.TOP); // frames hang on the head (the top block)
	}

	/** A post stacked on top takes over as the head: the frames move up to it. */
	void takeFramesFrom(LureBlockEntity below) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (below.frames.has(d)) {
				frames.set(d, true);
				frames.setItem(d, below.frames.item(d));
				below.frames.set(d, false);
			}
		}
		below.framesChanged();
		framesChanged();
	}

	@Override
	public void framesChanged() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	// ---- the stack -----------------------------------------------------------------------------------------

	private boolean isBottom() {
		return level != null && !level.getBlockState(worldPosition.below()).is(getBlockState().getBlock());
	}

	/** The lure blocks of this stack, bottom up (this one is the bottom). */
	private List<LureBlockEntity> stack() {
		List<LureBlockEntity> out = new ArrayList<>();
		BlockPos p = worldPosition;
		while (out.size() < MAX_HEIGHT && level.getBlockEntity(p) instanceof LureBlockEntity be) {
			out.add(be);
			p = p.above();
		}
		return out;
	}

	/** Each framed item and how many frames hold it, in the order first seen. */
	private Map<Item, Integer> groups(List<LureBlockEntity> stack) {
		Map<Item, Integer> g = new LinkedHashMap<>();
		for (LureBlockEntity be : stack) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				ItemStack f = be.frames.item(d);
				if (!f.isEmpty()) {
					g.merge(f.getItem(), 1, Integer::sum);
				}
			}
		}
		return g;
	}

	/** A lit redstone torch standing on the head (the stack's top block). */
	private boolean boosted(List<LureBlockEntity> stack) {
		BlockState above = level.getBlockState(stack.get(stack.size() - 1).worldPosition.above());
		return above.is(net.minecraft.world.level.block.Blocks.REDSTONE_TORCH) && above.getValue(net.minecraft.world.level.block.RedstoneTorchBlock.LIT);
	}

	/** Frames on the stack with nothing in them: each one amplifies every item group (owner, 2026-12-12). */
	private static int emptyFrames(List<LureBlockEntity> stack) {
		int n = 0;
		for (LureBlockEntity be : stack) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				if (be.frames.has(d) && be.frames.item(d).isEmpty()) {
					n++;
				}
			}
		}
		return n;
	}

	/** Reach for an item group: 8 blocks per frame holding that item and per empty frame, up to 32; doubled by a torch. */
	private int range(List<LureBlockEntity> stack, int frames) {
		return Math.min(MAX_RANGE, RANGE_PER_FRAME * (frames + emptyFrames(stack))) * (boosted(stack) ? BOOST : 1);
	}

	// ---- calling -------------------------------------------------------------------------------------------

	void serverTick(ServerLevel level, BlockPos pos) {
		long now = level.getGameTime();
		if (now % 20 != 0 || !isBottom()) {
			return;
		}
		if (called != null && !keepCalling(level, pos, now)) {
			called = null;
		}
		if (called == null && now >= nextCall) {
			List<LureBlockEntity> stack = stack();
			Map<Item, Integer> g = groups(stack);
			if (!g.isEmpty()) {
				List<Item> items = new ArrayList<>(g.keySet());
				Item item = items.get(Math.floorMod(turn++, items.size()));
				callFurthest(level, pos, now, new ItemStack(item), range(stack, g.get(item)), stack.size() >= 2);
			}
			nextCall = now + PERIOD;
		}
	}

	private boolean keepCalling(ServerLevel level, BlockPos pos, long now) {
		if (!(level.getEntity(called) instanceof net.minecraft.world.entity.Mob a) || !a.isAlive()) {
			return false;
		}
		double d = Math.sqrt(a.distanceToSqr(Vec3.atCenterOf(pos)));
		if (d <= ARRIVED) {
			// Arrived: let it go, free to wander off. It's a valid target again, but being close it won't be the furthest
			// while there are others to call (owner, 2026-12-12).
			dev.animalbreeder.ai.FeedGoal.release(a);
			return false;
		}
		if (d < bestDist - 1) {
			bestDist = d;
			calledAt = now;
		} else if (now - calledAt > PATIENCE) {
			dev.animalbreeder.ai.FeedGoal.release(a);
			givenUp.put(called, now + GIVE_UP_FOR);
			nextCall = now;
			return false;
		}
		FeederBlockEntity.steer(a, pos);
		return true;
	}

	private void callFurthest(ServerLevel level, BlockPos pos, long now, ItemStack item, int range, boolean adults) {
		givenUp.values().removeIf(until -> until < now);
		net.minecraft.world.entity.Mob best = null;
		double bestD = ARRIVED * 2;
		for (net.minecraft.world.entity.Mob a : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(pos).inflate(range, 8, range),
				net.minecraft.world.entity.Mob::isAlive)) {
			if (a.isBaby() == adults || givenUp.containsKey(a.getUUID()) || !dev.animalbreeder.LureTargets.matches(a, item) || a.isPassenger() || a.isVehicle()
					|| (a instanceof Leashable l && l.isLeashed()) || (a instanceof TamableAnimal t && t.isOrderedToSit())) {
				continue;
			}
			double d = Math.sqrt(a.distanceToSqr(Vec3.atCenterOf(pos)));
			if (d > bestD && d <= range) {
				bestD = d;
				best = a;
			}
		}
		if (best != null) {
			called = best.getUUID();
			calledAt = now;
			bestDist = bestD;
			FeederBlockEntity.steer(best, pos);
		}
	}

	public Component status(ServerLevel level) {
		List<LureBlockEntity> stack = stack();
		Map<Item, Integer> g = groups(stack);
		Component age = Component.translatable(stack.size() >= 2 ? "status.animal_breeder.lure_adults" : "status.animal_breeder.lure_young");
		if (g.isEmpty()) {
			return Component.translatable("status.animal_breeder.lure_no_frames", age);
		}
		net.minecraft.network.chat.MutableComponent line = Component.translatable(boosted(stack) ? "status.animal_breeder.lure_calls_boosted"
				: "status.animal_breeder.lure_calls", age);
		for (Map.Entry<Item, Integer> e : g.entrySet()) {
			line.append(" ").append(Component.translatable("status.animal_breeder.lure_group", new ItemStack(e.getKey()).getHoverName(),
					range(stack, e.getValue())));
		}
		if (called != null && level.getEntity(called) instanceof net.minecraft.world.entity.Mob a) {
			line.append(" ").append(Component.translatable("status.animal_breeder.lure_calling", a.getType().getDescription(),
					(int) Math.sqrt(a.distanceToSqr(Vec3.atCenterOf(worldPosition)))));
		}
		return line;
	}

	// ---- saving and sync -----------------------------------------------------------------------------------

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			frames.dropAll(level, pos);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		frames.save(out);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		frames.load(in);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		frames.writeSync(tag);
		return tag;
	}
}
