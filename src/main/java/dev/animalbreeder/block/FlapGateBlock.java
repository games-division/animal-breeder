// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Baby Gate (owner, 2026-12-12): a flap in a run. One block wide, it takes two blocks of height but stands 1.5 blocks
 * tall: two posts, a bar across their tops, and a flap hanging from the bar. A young animal it lets through pushes the
 * flap up and out of its way, one way only (towards {@code facing}). Frames go on the flap. The lower half does
 * everything; the upper half only reserves the space (like a door's).
 */
public class FlapGateBlock extends GateBlock {
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

	private static final Map<Direction, VoxelShape> LOWER_OUTLINE = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> LOWER_OPEN_OUTLINE = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> UPPER_OUTLINE = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> CLOSED = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> POSTS = new EnumMap<>(Direction.class);

	private static VoxelShape box(Direction f, double x0, double y0, double z0, double x1, double y1, double z1) {
		return switch (f) {
			case NORTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
			case EAST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> Block.box(x0, y0, z0, x1, y1, z1);
		};
	}

	static {
		for (Direction f : Direction.Plane.HORIZONTAL) {
			POSTS.put(f, Shapes.or(box(f, 0, 0, 6, 2, 16, 10), box(f, 14, 0, 6, 16, 16, 10)));
			LOWER_OUTLINE.put(f, box(f, 0, 0, 6, 16, 16, 10));
			LOWER_OPEN_OUTLINE.put(f, POSTS.get(f));
			UPPER_OUTLINE.put(f, box(f, 0, 0, 6, 16, 8, 10)); // the posts' tops and the bar
			CLOSED.put(f, box(f, 0, 0, 6, 16, 24, 10));
		}
	}

	public FlapGateBlock(Properties props) {
		super(props, Kind.BABY);
		registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HALF);
	}

	private static boolean lower(BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.LOWER;
	}

	/** The upper half answers for the lower one. */
	@Override
	public boolean allows(BlockGetter level, BlockPos pos, Entity entity) {
		BlockState state = level.getBlockState(pos);
		return super.allows(level, state.is(this) && !lower(state) ? pos.below() : pos, entity);
	}

	// ---- placing: two blocks tall, like a door ----------------------------------------------------------------

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockPos pos = ctx.getClickedPos();
		if (pos.getY() >= ctx.getLevel().getMaxY() || !ctx.getLevel().getBlockState(pos.above()).canBeReplaced(ctx)) {
			return null;
		}
		return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()).setValue(HALF, DoubleBlockHalf.LOWER)
				.setValue(OPEN, false).setValue(POWERED, false).setValue(IN_WALL, false);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
	}

	/** A half without the other goes (the lower half drops the gate). */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
			BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		if (dir == (lower(state) ? Direction.UP : Direction.DOWN)) {
			return neighborState.is(this) && neighborState.getValue(HALF) != state.getValue(HALF) ? state : Blocks.AIR.defaultBlockState();
		}
		return state;
	}

	/** Breaking the upper half in creative mustn't drop the gate from the lower half. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.preventsBlockDrops() && !lower(state) && level.getBlockState(pos.below()).is(this)) {
			level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	// ---- shapes ---------------------------------------------------------------------------------------------

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		Direction f = state.getValue(FACING);
		if (!lower(state)) {
			return UPPER_OUTLINE.get(f);
		}
		return (state.getValue(OPEN) ? LOWER_OPEN_OUTLINE : LOWER_OUTLINE).get(f);
	}

	/** As the adult gate: clear for animals it lets through, 1.5 blocks high for everything else (the lower half). */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		if (!lower(state)) {
			return Shapes.empty(); // the lower half's shape already reaches 1.5 blocks
		}
		Direction f = state.getValue(FACING);
		if (ctx instanceof EntityCollisionContext ec && ec.getEntity() != null) {
			if (ec.getEntity() instanceof Player && state.getValue(OPEN) && level.getBlockEntity(pos) instanceof GateBlockEntity be && be.playerOpen()) {
				return POSTS.get(f);
			}
			return allows(level, pos, ec.getEntity()) ? Shapes.empty() : CLOSED.get(f);
		}
		return state.getValue(OPEN) ? Shapes.empty() : CLOSED.get(f);
	}

	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return lower(state) ? POSTS.get(state.getValue(FACING)) : Shapes.empty();
	}

	// ---- opening (the lower half runs it) --------------------------------------------------------------------

	@Override
	boolean runsTick(BlockState state) {
		return lower(state);
	}

	@Override
	void setOpen(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
		if (!lower(state)) {
			pos = pos.below();
			state = level.getBlockState(pos);
			if (!state.is(this)) {
				return;
			}
		}
		if (state.getValue(OPEN) == open) {
			return;
		}
		level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
		BlockState up = level.getBlockState(pos.above());
		if (up.is(this)) {
			level.setBlock(pos.above(), up.setValue(OPEN, open), Block.UPDATE_ALL);
		}
		level.playSound(null, pos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 0.7f,
				level.getRandom().nextFloat() * 0.1f + 1.1f);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return lower(state) ? new GateBlockEntity(pos, state) : null;
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return lower(state) ? super.getTicker(level, state, type) : null;
	}
}
