// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A feeder trough: the Breeder (adults that are ready eat and go into love mode) or the Nursery (babies eat and grow
 * faster). 27 slots of food, like a barrel. The trough runs along its axis (the player's facing when placed).
 */
public class FeederBlock extends BaseEntityBlock {
	/** BREEDER: any animal it has food for; FILTERED: a Breeder with a frame on its long sides that sets the animal. */
	public enum Kind { BREEDER, FILTERED, NURSERY }

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Joined to the trough on its negative end (west / north) or positive end (east / south): that end wall is gone. */
	public static final BooleanProperty NEG = BooleanProperty.create("neg");
	public static final BooleanProperty POS = BooleanProperty.create("pos");

	private static final VoxelShape BODY_X = Shapes.or(Block.box(0, 0, 1, 16, 2, 15), // floor
			Block.box(0, 2, 1, 16, 9, 3), Block.box(0, 2, 13, 16, 9, 15)); // long sides
	private static final VoxelShape NEG_X = Block.box(0, 2, 3, 2, 9, 13);
	private static final VoxelShape POS_X = Block.box(14, 2, 3, 16, 9, 13);
	private static final VoxelShape BODY_Z = Shapes.or(Block.box(1, 0, 0, 15, 2, 16),
			Block.box(1, 2, 0, 3, 9, 16), Block.box(13, 2, 0, 15, 9, 16));
	private static final VoxelShape NEG_Z = Block.box(3, 2, 0, 13, 9, 2);
	private static final VoxelShape POS_Z = Block.box(3, 2, 14, 13, 9, 16);
	/** Fence height, so animals can't climb onto the trough and out of a pen (owner, 2026-12-12). */
	private static final VoxelShape COLLISION_X = Block.box(0, 0, 1, 16, 24, 15);
	private static final VoxelShape COLLISION_Z = Block.box(1, 0, 0, 15, 24, 16);

	private final Kind kind;

	public FeederBlock(Properties props, Kind kind) {
		super(props);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(NEG, false).setValue(POS, false));
	}

	public Kind kind() {
		return kind;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, NEG, POS);
	}

	/**
	 * Lengthwise along the player's facing; placed against the end of a lone trough of the same kind, it continues
	 * that trough. Like chests, troughs join in **pairs** (owner,
	 * 2026-12-12: a joined trough shows one combined inventory): a trough that is already joined takes no third.
	 */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction.Axis axis = ctx.getHorizontalDirection().getAxis();
		Direction face = ctx.getClickedFace();
		if (face.getAxis().isHorizontal()) {
			BlockState against = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(face.getOpposite()));
			if (against.is(this) && against.getValue(AXIS) == face.getAxis()) {
				axis = face.getAxis();
			}
		}
		BlockState state = defaultBlockState().setValue(AXIS, axis);
		for (Direction d : new Direction[]{negative(axis), negative(axis).getOpposite()}) {
			BlockPos n = ctx.getClickedPos().relative(d);
			BlockState other = ctx.getLevel().getBlockState(n);
			if (other.is(this) && other.getValue(AXIS) == axis && !isJoined(other)
					) {
				return state.setValue(d == negative(axis) ? NEG : POS, true);
			}
		}
		return state;
	}

	private static Direction negative(Direction.Axis axis) {
		return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
	}

	public static boolean isJoined(BlockState state) {
		return state.getValue(NEG) || state.getValue(POS);
	}

	/** The other half of a joined trough, or null. */
	public static Direction partnerDir(BlockState state) {
		Direction neg = negative(state.getValue(AXIS));
		return state.getValue(NEG) ? neg : state.getValue(POS) ? neg.getOpposite() : null;
	}

	/** Does {@code other} (on side {@code dir} of a trough with this state) point back at it? */
	private boolean pointsBack(BlockState state, Direction dir, BlockState other) {
		if (!other.is(this) || other.getValue(AXIS) != state.getValue(AXIS)) {
			return false;
		}
		return other.getValue(dir.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? POS : NEG);
	}

	/** Pairs keep while both halves point at each other; a lone trough joins a new neighbour that points at it. */
	@Override
	protected BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks,
			BlockPos pos, Direction dir, BlockPos neighborPos, BlockState neighborState, net.minecraft.util.RandomSource random) {
		if (dir.getAxis() != state.getValue(AXIS)) {
			return state;
		}
		BooleanProperty side = dir.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? NEG : POS;
		boolean back = pointsBack(state, dir, neighborState);
		if (state.getValue(side)) {
			return back ? state : state.setValue(side, false);
		}
		return !isJoined(state) && back ? state.setValue(side, true) : state;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide()) {
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS); // the key (animal sign) to clients
		}
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return switch (rotation) {
			case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
			default -> state;
		}; // joins are re-worked out by updateShape
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		boolean x = state.getValue(AXIS) == Direction.Axis.X;
		VoxelShape shape = x ? BODY_X : BODY_Z;
		if (!state.getValue(NEG)) {
			shape = Shapes.or(shape, x ? NEG_X : NEG_Z);
		}
		if (!state.getValue(POS)) {
			shape = Shapes.or(shape, x ? POS_X : POS_Z);
		}
		return shape;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(AXIS) == Direction.Axis.X ? COLLISION_X : COLLISION_Z;
	}

	/** Did the click land on the frame (a Filtered Breeder's long side, outside face)? */
	private boolean onFrame(BlockState state, BlockHitResult hit) {
		Direction face = hit.getDirection();
		return kind == Kind.FILTERED && face.getAxis().isHorizontal() && face.getAxis() != state.getValue(AXIS);
	}

	/** An item on the frame puts one in (like an item frame), if the frame is empty; anything else opens the trough. */
	@Override
	protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
		if (!onFrame(state, hit) || !(level.getBlockEntity(pos) instanceof FeederBlockEntity be) || !be.filter().isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			be.setFilter(stack.copyWithCount(1));
			stack.consume(1, player);
			level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_ADD_ITEM, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (onFrame(state, hit) && level.getBlockEntity(pos) instanceof FeederBlockEntity framed && !framed.filter().isEmpty()) {
			if (!level.isClientSide()) { // empty hand on a filled frame: take the item back
				net.minecraft.world.item.ItemStack out = framed.filter();
				framed.setFilter(net.minecraft.world.item.ItemStack.EMPTY);
				if (!player.addItem(out)) {
					Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, out);
				}
				level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_REMOVE_ITEM, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
			}
			return InteractionResult.SUCCESS;
		}
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof FeederBlockEntity be) {
			player.openMenu(be.menuProvider()); // a joined pair opens as one 54-slot trough
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof FeederBlockEntity be
				? net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromContainer(be) : 0;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FeederBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.FEEDER, FeederBlockEntity::serverTick);
	}
}
