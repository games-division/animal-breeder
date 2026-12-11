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
	public enum Kind { BREEDER, NURSERY }

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Joined to the trough on its negative end (west / north) or positive end (east / south): that end wall is gone. */
	public static final BooleanProperty NEG = BooleanProperty.create("neg");
	public static final BooleanProperty POS = BooleanProperty.create("pos");

	// 10 wide, so which way a trough runs is plain to see. A closed end stops 1 px short of the block edge, leaving room
	// for an end frame; a joined end runs to the edge to meet its partner (owner, 2026-12-12).
	private static final VoxelShape MID_X = Shapes.or(Block.box(3, 0, 3, 13, 2, 13), // floor
			Block.box(3, 2, 3, 13, 9, 5), Block.box(3, 2, 11, 13, 9, 13)); // long sides
	private static final VoxelShape NEG_OPEN_X = Shapes.or(Block.box(0, 0, 3, 3, 2, 13), Block.box(0, 2, 3, 3, 9, 5), Block.box(0, 2, 11, 3, 9, 13));
	private static final VoxelShape NEG_CLOSED_X = Shapes.or(Block.box(1, 0, 3, 3, 2, 13), Block.box(1, 2, 3, 3, 9, 13));
	private static final VoxelShape POS_OPEN_X = Shapes.or(Block.box(13, 0, 3, 16, 2, 13), Block.box(13, 2, 3, 16, 9, 5), Block.box(13, 2, 11, 16, 9, 13));
	private static final VoxelShape POS_CLOSED_X = Shapes.or(Block.box(13, 0, 3, 15, 2, 13), Block.box(13, 2, 3, 15, 9, 13));

	/** The X-axis shape turned to run along Z (x ↔ z). */
	private static VoxelShape toZ(VoxelShape x) {
		VoxelShape[] out = {Shapes.empty()};
		x.forAllBoxes((x0, y0, z0, x1, y1, z1) -> out[0] = Shapes.or(out[0], Shapes.box(z0, y0, x0, z1, y1, x1)));
		return out[0];
	}

	private static final VoxelShape[] SHAPES = new VoxelShape[8]; // [axisZ][neg][pos]
	private static final VoxelShape[] COLLISION = new VoxelShape[8];

	static {
		for (int i = 0; i < 8; i++) {
			boolean z = (i & 4) != 0, neg = (i & 2) != 0, pos = (i & 1) != 0;
			VoxelShape x = Shapes.or(MID_X, neg ? NEG_OPEN_X : NEG_CLOSED_X, pos ? POS_OPEN_X : POS_CLOSED_X);
			// Fence height, so animals can't climb onto the trough and out of a pen (owner, 2026-12-12).
			VoxelShape c = Block.box(neg ? 0 : 1, 0, 3, pos ? 16 : 15, 24, 13);
			SHAPES[i] = z ? toZ(x) : x;
			COLLISION[i] = z ? toZ(c) : c;
		}
	}

	private static int shapeIndex(BlockState state) {
		return (state.getValue(AXIS) == Direction.Axis.Z ? 4 : 0) | (state.getValue(NEG) ? 2 : 0) | (state.getValue(POS) ? 1 : 0);
	}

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
	 * Lengthwise along the player's facing; placed against the end of a lone trough of the same kind, it continues that
	 * trough (owner, 2026-12-12: end to end only). Sneak to place without joining. Like chests, troughs join in pairs: a
	 * trough that is already joined takes no third.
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
		if (ctx.isSecondaryUseActive()) {
			return state;
		}
		for (Direction d : new Direction[]{negative(axis), negative(axis).getOpposite()}) {
			BlockState other = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d));
			if (other.is(this) && other.getValue(AXIS) == axis && !isJoined(other)) {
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
	/** A join or split changes what a pair's halves show as full. */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
		super.onPlace(state, level, pos, old, moved);
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FeederBlockEntity be) {
			be.refreshFill();
		}
	}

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
		return SHAPES[shapeIndex(state)];
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return COLLISION[shapeIndex(state)];
	}

	/**
	 * Sneak + right-click a face with an item frame fits a frame there (owner, 2026-12-12): a long side, or an end that
	 * isn't joined. Called from the use-block event, so vanilla never hangs an item frame entity on a trough.
	 */
	public static InteractionResult fitFrame(Level level, BlockPos pos, Player player, net.minecraft.world.item.ItemStack stack, Direction face) {
		BlockState state = level.getBlockState(pos);
		if (!(level.getBlockEntity(pos) instanceof FeederBlockEntity be) || !FeederBlockEntity.canFrame(state, face) || be.hasFrame(face)) {
			return InteractionResult.FAIL; // no frame here (top, a joined end, already framed): and no vanilla frame either
		}
		if (!level.isClientSide()) {
			be.setFrame(face, true);
			stack.consume(1, player);
			level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
		}
		return InteractionResult.SUCCESS;
	}

	/** An item on an empty frame goes in (one of it, like an item frame). Anything else opens the trough. */
	@Override
	protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
		Direction face = hit.getDirection();
		if (!(level.getBlockEntity(pos) instanceof FeederBlockEntity be) || !be.hasFrame(face) || !be.frameItem(face).isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			be.setFrameItem(face, stack);
			stack.consume(1, player);
			level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_ADD_ITEM, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Empty hand on a frame: take its item out; on an empty frame, sneak to take the frame off. Elsewhere: open the
	 * trough (a joined pair as one) and say how feeding is going.
	 */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		Direction face = hit.getDirection();
		if (level.getBlockEntity(pos) instanceof FeederBlockEntity framed && framed.hasFrame(face)) {
			net.minecraft.world.item.ItemStack out = framed.frameItem(face);
			if (!out.isEmpty() || player.isSecondaryUseActive()) {
				if (!level.isClientSide()) {
					if (out.isEmpty()) {
						out = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ITEM_FRAME);
						framed.setFrame(face, false);
						level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
					} else {
						framed.setFrameItem(face, net.minecraft.world.item.ItemStack.EMPTY);
						level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_REMOVE_ITEM, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
					}
					if (!player.addItem(out)) {
						Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, out);
					}
				}
				return InteractionResult.SUCCESS;
			}
		}
		if (level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof FeederBlockEntity be) {
			player.openMenu(be.menuProvider()); // a joined pair opens as one 54-slot trough
			player.sendOverlayMessage(be.status(sl));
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
