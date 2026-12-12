// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A gate half's frames; the LEFT half also opens and shuts the gate. */
public class GateBlockEntity extends BlockEntity implements Frames.Holder {
	private final Frames frames = new Frames();
	private String wood = "oak";

	/** The gate's timber (see ModComponents.WOOD). */
	public String wood() {
		return wood;
	}

	@Override
	protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter components) {
		super.applyImplicitComponents(components);
		String w = components.get(dev.animalbreeder.registry.ModComponents.WOOD);
		wood = w != null && dev.animalbreeder.registry.ModComponents.WOODS.contains(w) ? w : "oak";
	}

	@Override
	protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);
		builder.set(dev.animalbreeder.registry.ModComponents.WOOD, wood);
	}

	@Override
	public void removeComponentsFromTag(ValueOutput out) {
		super.removeComponentsFromTag(out);
		out.discard("wood");
	}

	public GateBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.GATE, pos, state);
	}

	@Override
	public Frames frames() {
		return frames;
	}

	@Override
	public boolean canFrame(BlockState state, Direction face) {
		return GateBlock.canFrame(state, face);
	}

	@Override
	public void framesChanged() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private int timer;
	/** Opened by a player: stays open (and lets players through) until a player shuts it. */
	private boolean playerOpen;

	public boolean playerOpen() {
		return playerOpen;
	}

	public void setPlayerOpen(boolean on) {
		if (playerOpen != on) {
			playerOpen = on;
			setChanged();
		}
	}

	/** Open the gate (a pair together) while an animal it lets through is near, shut it when none is. */
	void serverTick(net.minecraft.server.level.ServerLevel level, BlockPos pos, BlockState state) {
		if (++timer % 5 != 0 || !(state.getBlock() instanceof GateBlock gate) || playerOpen || !gate.runsTick(state)) {
			return; // held open by a player
		}
		boolean paired = GateBlock.isPaired(level, pos, state);
		if (paired && state.getValue(GateBlock.HINGE) == net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT) {
			return; // a pair is run by its left-hung gate
		}
		net.minecraft.world.phys.AABB near = paired
				? new net.minecraft.world.phys.AABB(pos).minmax(new net.minecraft.world.phys.AABB(GateBlock.partnerPos(pos, state))).inflate(1.5, 0.5, 1.5)
				: new net.minecraft.world.phys.AABB(pos).inflate(1.5, 0.5, 1.5);
		boolean anyone = !level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, near, a -> a.isAlive() && gate.allows(level, pos, a)).isEmpty();
		gate.setOpen(level, pos, state, anyone);
	}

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
		out.putString("wood", wood);
		if (playerOpen) {
			out.putBoolean("player_open", true);
		}
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		frames.load(in);
		wood = in.getStringOr("wood", "oak");
		playerOpen = in.getBooleanOr("player_open", false);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		frames.writeSync(tag);
		tag.putString("wood", wood);
		return tag;
	}
}
