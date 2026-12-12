// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lure (owner, 2026-12-12): a post that stacks like a fence post, with a head block on top. One block high it calls young
 * animals, two (or more) high it calls grown ones. Frames hang on the head's four sides (sneak + right-click with an item
 * frame); each frame holding an item says what to call and adds 8 blocks of range for it (a chunk across), up to 32
 * blocks with four frames. Animals by key item or food; hostile mobs by what they drop (see LureTargets). The bottom
 * block does the calling.
 */
public class LureBlock extends BaseEntityBlock {
	/** Nothing lure-like above: this block wears the cap. */
	public static final BooleanProperty TOP = BooleanProperty.create("top");

	// The top block carries the head: a block just wide enough (8 px) for a frame to hang flat on each side without
	// overhanging (owner, 2026-12-12). Stack more posts and the head moves up to the new top.
	private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);
	private static final VoxelShape POST_TOP = Shapes.or(Block.box(6, 0, 6, 10, 8, 10), Block.box(4, 8, 4, 12, 16, 12));

	public LureBlock(Properties props) {
		super(props);
		registerDefaultState(stateDefinition.any().setValue(TOP, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(TOP);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return defaultBlockState().setValue(TOP, !ctx.getLevel().getBlockState(ctx.getClickedPos().above()).is(this));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
			BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		return dir == Direction.UP ? state.setValue(TOP, !neighborState.is(this)) : state;
	}

	/** Stacked onto a lure: take over its head's frames. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && level.getBlockEntity(pos.below()) instanceof LureBlockEntity below && level.getBlockEntity(pos) instanceof LureBlockEntity be) {
			be.takeFramesFrom(below);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(TOP) ? POST_TOP : POST;
	}

	/** Fence height, like a fence post. */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return Block.box(6, 0, 6, 10, 24, 10);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		InteractionResult r = Frames.useItem(level, pos, player, stack, hit.getDirection());
		if (r != null) {
			return r; // an item into an empty frame
		}
		// No storage to open, so no sneaking needed (owner, 2026-12-12): an item frame fits a frame on the head...
		if (stack.is(net.minecraft.world.item.Items.ITEM_FRAME) && hit.getDirection().getAxis().isHorizontal()
				&& level.getBlockEntity(pos) instanceof LureBlockEntity be && be.canFrame(state, hit.getDirection()) && !be.frames().has(hit.getDirection())) {
			return Frames.fit(level, pos, player, stack, hit.getDirection());
		}
		// ...and anything else is used as normal: a lure post clicked onto the top stacks it.
		return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
	}

	/** Frames first; otherwise say what the lure is doing. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		InteractionResult r = Frames.useEmptyHand(level, pos, player, hit.getDirection());
		if (r != null) {
			return r;
		}
		if (level instanceof ServerLevel sl) {
			BlockPos bottom = pos;
			while (level.getBlockState(bottom.below()).is(this)) {
				bottom = bottom.below();
			}
			if (level.getBlockEntity(bottom) instanceof LureBlockEntity be) {
				player.sendOverlayMessage(be.status(sl));
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LureBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.LURE, (l, p, s, be) -> be.serverTick((ServerLevel) l, p));
	}
}
