// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Adult Gate and Baby Gate (DESIGN.md §4): a fence gate that never opens, but lets animals of its age through (grown
 * ones, or young ones) and stops everything else, players included. Frames on its two faces narrow it to certain
 * animals, as on troughs. Fences join it like a fence gate. Animals plan routes through it only if they may pass
 * ({@link dev.animalbreeder.mixin.WalkNodeEvaluatorMixin}).
 */
public class GateBlock extends FenceGateBlock implements EntityBlock {
	public enum Kind { ADULT, BABY }

	private final Kind kind;

	public GateBlock(Properties props, Kind kind) {
		super(kind == Kind.ADULT ? WoodType.SPRUCE : WoodType.BIRCH, props);
		this.kind = kind;
	}

	public Kind kind() {
		return kind;
	}

	/** May this entity pass the gate at {@code pos}? Only animals of the gate's age that its frames (if any) allow. */
	public boolean allows(BlockGetter level, BlockPos pos, Entity entity) {
		if (!(entity instanceof Animal a) || a.isBaby() != (kind == Kind.BABY)) {
			return false;
		}
		return !(level.getBlockEntity(pos) instanceof GateBlockEntity be) || !be.frames().filtering() || be.frames().anyAllows(a);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockState state = super.getStateForPlacement(ctx);
		return state == null ? null : state.setValue(OPEN, false).setValue(POWERED, false);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		if (ctx instanceof EntityCollisionContext ec && ec.getEntity() != null && allows(level, pos, ec.getEntity())) {
			return Shapes.empty();
		}
		return super.getCollisionShape(state.setValue(OPEN, false), level, pos, ctx);
	}

	/** Never opens: an empty hand only works its frames. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		InteractionResult r = Frames.useEmptyHand(level, pos, player, hit.getDirection());
		return r != null ? r : InteractionResult.PASS;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		InteractionResult r = Frames.useItem(level, pos, player, stack, hit.getDirection());
		return r != null ? r : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** Redstone doesn't open it either. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean moved) {
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GateBlockEntity(pos, state);
	}

	/** Frames go on the gate's two faces (the ones you look at it through). */
	public static boolean canFrame(BlockState state, Direction face) {
		return face.getAxis().isHorizontal() && face.getAxis() == state.getValue(FACING).getAxis();
	}
}
