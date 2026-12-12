// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.registry.ModBlockEntities;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * The Lure's calling (owner, 2026-12-12): every {@link #PERIOD} ticks it picks the furthest animal within {@link #RANGE}
 * blocks that its item matches and walks it here, one at a time. An animal that makes no headway (a gate that won't
 * let it through, a wall) is given up on for {@link #GIVE_UP_FOR} ticks and the next furthest is called.
 */
public class LureBlockEntity extends BlockEntity {
	public static final int RANGE = 32;
	public static final int PERIOD = 600; // 30 s between calls
	private static final int ARRIVED = 3; // blocks
	private static final int PATIENCE = 400; // 20 s to make headway
	private static final int GIVE_UP_FOR = 6000; // 5 min

	private ItemStack item = ItemStack.EMPTY;
	private UUID called;
	private long calledAt, nextCall;
	private double bestDist;
	private final Map<UUID, Long> givenUp = new HashMap<>();

	public LureBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.LURE, pos, state);
	}

	public ItemStack item() {
		return item.copy();
	}

	public void setItem(ItemStack stack) {
		item = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		called = null;
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	void serverTick(ServerLevel level, BlockPos pos) {
		long now = level.getGameTime();
		if (now % 20 != 0 || item.isEmpty()) {
			return;
		}
		if (called != null && !keepCalling(level, pos, now)) {
			called = null;
		}
		if (called == null && now >= nextCall) {
			callFurthest(level, pos, now);
			nextCall = now + PERIOD;
		}
	}

	/** Walk the called animal on; false once it has arrived, gone, or made no headway for a while. */
	private boolean keepCalling(ServerLevel level, BlockPos pos, long now) {
		if (!(level.getEntity(called) instanceof Animal a) || !a.isAlive()) {
			return false;
		}
		double d = Math.sqrt(a.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)));
		if (d <= ARRIVED) {
			return false;
		}
		if (d < bestDist - 1) {
			bestDist = d;
			calledAt = now; // headway: patience starts again
		} else if (now - calledAt > PATIENCE) {
			givenUp.put(called, now + GIVE_UP_FOR);
			nextCall = now; // try the next one straight away
			return false;
		}
		FeederBlockEntity.steer(a, pos);
		return true;
	}

	private void callFurthest(ServerLevel level, BlockPos pos, long now) {
		givenUp.values().removeIf(until -> until < now);
		Animal best = null;
		double bestD = ARRIVED * 2;
		for (Animal a : level.getEntitiesOfClass(Animal.class, new AABB(pos).inflate(RANGE, 8, RANGE), Animal::isAlive)) {
			if (givenUp.containsKey(a.getUUID()) || !Frames.matches(a, item) || a.isPassenger() || a.isVehicle()
					|| (a instanceof Leashable l && l.isLeashed()) || (a instanceof TamableAnimal t && t.isOrderedToSit())) {
				continue;
			}
			double d = Math.sqrt(a.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)));
			if (d > bestD) {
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
		if (called != null && level.getEntity(called) instanceof Animal a) {
			return Component.translatable("status.animal_breeder.lure_calling", a.getType().getDescription(),
					(int) Math.sqrt(a.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(worldPosition))));
		}
		return Component.translatable("status.animal_breeder.lure_idle", (int) Math.max(0, (nextCall - level.getGameTime()) / 20));
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null && !item.isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, item);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		if (!item.isEmpty()) {
			out.store("item", ItemStack.CODEC, item);
		}
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		item = in.read("item", ItemStack.CODEC)
				.or(() -> in.read("item_id", BuiltInRegistries.ITEM.byNameCodec()).map(ItemStack::new)) // client sync
				.orElse(ItemStack.EMPTY);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		if (!item.isEmpty()) {
			tag.putString("item_id", BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
		}
		return tag;
	}
}
