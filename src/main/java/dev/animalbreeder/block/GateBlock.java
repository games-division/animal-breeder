// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.registry.ModBlockEntities;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Adult Gate and Baby Gate (owner, 2026-12-12): a farm gate, one block, that pairs with a matching gate beside it into a
 * double gate, each half hung on its own outer post (like chests pair). It swings open only when an animal it lets through (its age, and its frames' animals if any hold an item) comes
 * near, and shuts behind it; players and every other animal are blocked even while it's open. Fences join its posts.
 * Animals plan routes through it only if they may pass ({@link dev.animalbreeder.mixin.WalkNodeEvaluatorMixin}).
 * <p>
 * State: {@code facing} (the side the gate swings towards), {@code type} (SINGLE, or the LEFT / RIGHT half of a pair:
 * LEFT has its post on the placer's left), {@code open}. Built on the fence gate so fences connect to it.
 */
public class GateBlock extends FenceGateBlock implements EntityBlock {
	public enum Kind { ADULT, BABY }

	/** SINGLE: a lone gate; LEFT / RIGHT: the two halves of a pair (LEFT's partner is to the placer's right). */
	public static final EnumProperty<ChestType> TYPE = BlockStateProperties.CHEST_TYPE;

	private final Kind kind;

	public GateBlock(Properties props, Kind kind) {
		super(kind == Kind.ADULT ? WoodType.SPRUCE : WoodType.BIRCH, props);
		this.kind = kind;
		registerDefaultState(defaultBlockState().setValue(TYPE, ChestType.SINGLE));
	}

	public Kind kind() {
		return kind;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TYPE);
	}

	// ---- who passes ----------------------------------------------------------------------------------------

	/** May this entity pass the gate at {@code pos}? Animals of its age that the frames of either half allow. */
	public boolean allows(BlockGetter level, BlockPos pos, Entity entity) {
		if (!(entity instanceof Animal a) || a.isBaby() != (kind == Kind.BABY)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		boolean filtering = false;
		for (BlockPos p : state.getBlock() == this && isPaired(state) ? new BlockPos[]{pos, partnerPos(pos, state)} : new BlockPos[]{pos}) {
			if (level.getBlockEntity(p) instanceof GateBlockEntity be) {
				if (be.frames().anyAllows(a)) {
					return true;
				}
				filtering |= be.frames().filtering();
			}
		}
		return !filtering;
	}

	public static boolean isPaired(BlockState state) {
		return state.getValue(TYPE) != ChestType.SINGLE;
	}

	/** The other half's position: to the placer's right of a LEFT half, to the left of a RIGHT half (SINGLE: right). */
	public static BlockPos partnerPos(BlockPos pos, BlockState state) {
		Direction f = state.getValue(FACING);
		return pos.relative(state.getValue(TYPE) == ChestType.RIGHT ? f.getCounterClockWise() : f.getClockWise());
	}

	// ---- placing and pairing (owner, 2026-12-12: single blocks that pair up, like chests) ---------------------

	/**
	 * A single gate facing the way the player looks. Placed beside a lone gate of the same kind facing the same way, the
	 * two pair into a double gate (sneak to place without pairing).
	 */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction facing = ctx.getHorizontalDirection();
		BlockState state = defaultBlockState().setValue(FACING, facing).setValue(TYPE, ChestType.SINGLE)
				.setValue(OPEN, false).setValue(POWERED, false).setValue(IN_WALL, false);
		if (ctx.isSecondaryUseActive()) {
			return state;
		}
		BlockPos pos = ctx.getClickedPos();
		if (lonePartner(ctx.getLevel().getBlockState(pos.relative(facing.getClockWise())), facing)) {
			return state.setValue(TYPE, ChestType.LEFT); // the lone gate on our right becomes RIGHT (updateShape)
		}
		if (lonePartner(ctx.getLevel().getBlockState(pos.relative(facing.getCounterClockWise())), facing)) {
			return state.setValue(TYPE, ChestType.RIGHT);
		}
		return state;
	}

	private boolean lonePartner(BlockState other, Direction facing) {
		return other.is(this) && other.getValue(FACING) == facing && other.getValue(TYPE) == ChestType.SINGLE;
	}

	/** Does {@code other}, on side {@code dir} of a gate in {@code state}, pair with it (pointing back at it)? */
	private boolean pointsBack(BlockState state, Direction dir, BlockState other) {
		if (!other.is(this) || other.getValue(FACING) != state.getValue(FACING)) {
			return false;
		}
		Direction f = state.getValue(FACING);
		ChestType want = dir == f.getClockWise() ? ChestType.RIGHT : dir == f.getCounterClockWise() ? ChestType.LEFT : null;
		return want != null && other.getValue(TYPE) == want;
	}

	/** Pairs hold while both halves point at each other; a lone gate pairs with a new neighbour that points at it. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
			BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		Direction f = state.getValue(FACING);
		if (dir != f.getClockWise() && dir != f.getCounterClockWise()) {
			return state;
		}
		boolean back = pointsBack(state, dir, neighborState);
		if (isPaired(state)) {
			if (!partnerPos(pos, state).equals(neighborPos)) {
				return state; // not our partner's side
			}
			return back ? state : state.setValue(TYPE, ChestType.SINGLE).setValue(OPEN, false);
		}
		if (back) {
			return state.setValue(TYPE, dir == f.getClockWise() ? ChestType.LEFT : ChestType.RIGHT).setValue(OPEN, neighborState.getValue(OPEN));
		}
		return state;
	}

	// ---- shapes --------------------------------------------------------------------------------------------

	private static final Map<Direction, VoxelShape> CLOSED = new EnumMap<>(Direction.class); // posts + leaves, fence height
	private static final Map<Direction, VoxelShape> CLOSED_OUTLINE = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> POST_LEFT = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> POST_RIGHT = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> POSTS_SINGLE = new EnumMap<>(Direction.class);

	/** A box given for facing south (gate along X, swinging towards +Z), turned to {@code facing}. */
	private static VoxelShape box(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
		return switch (facing) {
			case NORTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
			case EAST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> Block.box(x0, y0, z0, x1, y1, z1);
		};
	}

	static {
		for (Direction f : Direction.Plane.HORIZONTAL) {
			CLOSED.put(f, box(f, 0, 0, 6, 16, 24, 10));
			CLOSED_OUTLINE.put(f, box(f, 0, 0, 7, 16, 16, 9));
			POST_LEFT.put(f, box(f, 14, 0, 6, 16, 16, 10)); // LEFT half: post on its east side when facing south
			POST_RIGHT.put(f, box(f, 0, 0, 6, 2, 16, 10));
			POSTS_SINGLE.put(f, Shapes.or(POST_LEFT.get(f), POST_RIGHT.get(f)));
		}
	}

	private static VoxelShape post(BlockState state) {
		return (switch (state.getValue(TYPE)) { case LEFT -> POST_LEFT; case RIGHT -> POST_RIGHT; default -> POSTS_SINGLE; }).get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(OPEN) ? post(state) : CLOSED_OUTLINE.get(state.getValue(FACING));
	}

	/**
	 * Allowed animals pass freely. Other entities (players included) meet a fence-height gate, open or not. With no
	 * entity (vanilla's walking code asks so, to decide whether to jump), an open gate is clear: otherwise animals let
	 * through would keep trying to jump it.
	 */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		if (ctx instanceof EntityCollisionContext ec && ec.getEntity() != null) {
			return allows(level, pos, ec.getEntity()) ? Shapes.empty() : CLOSED.get(state.getValue(FACING));
		}
		return state.getValue(OPEN) ? Shapes.empty() : CLOSED.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return post(state);
	}

	// ---- interaction: never opens by hand; frames as on troughs ---------------------------------------------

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

	/** Redstone doesn't open it. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean moved) {
	}

	/** Frames go on the gate's two faces (the ones you look at it through). */
	public static boolean canFrame(BlockState state, Direction face) {
		return !state.getValue(OPEN) && face.getAxis().isHorizontal() && face.getAxis() == state.getValue(FACING).getAxis();
	}

	// ---- opening -------------------------------------------------------------------------------------------

	/** Open both halves (with the gate sound) or shut them. Called by the LEFT half's block entity. */
	static void setOpen(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
		if (state.getValue(OPEN) == open) {
			return;
		}
		level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
		BlockPos other = partnerPos(pos, state);
		BlockState os = level.getBlockState(other);
		if (isPaired(state) && os.is(state.getBlock())) {
			level.setBlock(other, os.setValue(OPEN, open), Block.UPDATE_ALL);
		}
		level.playSound(null, pos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1.0f,
				level.getRandom().nextFloat() * 0.1f + 0.9f);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GateBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() || state.getValue(TYPE) == ChestType.RIGHT ? null // a pair is run by its LEFT half
				: type == ModBlockEntities.GATE ? (l, p, s, be) -> ((GateBlockEntity) be).serverTick((ServerLevel) l, p, s) : null;
	}
}
