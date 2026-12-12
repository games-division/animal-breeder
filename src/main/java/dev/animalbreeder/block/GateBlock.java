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
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Adult Gate and Baby Gate (owner, 2026-12-12): a one-block farm gate hung from a post on one side, placed like a door
 * (facing and hinge side); two side by side with opposite hinges are a pair and open together. It swings open only when an animal it lets through (its age, and its frames' animals if any hold an item) comes
 * near on its back side, and shuts behind it. One way: animals cross only towards the side it swings to. Players and
 * every other animal are blocked even while it's open. Fences join its posts.
 * Animals plan routes through it only if they may pass ({@link dev.animalbreeder.mixin.WalkNodeEvaluatorMixin}).
 * <p>
 * State: {@code facing} (the side the gate swings towards, and the only way animals cross), {@code hinge}, {@code open}. Built on the fence gate so fences connect to it.
 */
public class GateBlock extends FenceGateBlock implements EntityBlock {
	public enum Kind { ADULT, BABY }

	/**
	 * Which side the gate hangs from, as on a door: LEFT has its post on the left as you look the way it opens, RIGHT on
	 * the right. A LEFT gate with a RIGHT gate on its right, facing the same way, is a pair: they open together.
	 */
	public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;

	private final Kind kind;

	public GateBlock(Properties props, Kind kind) {
		super(WoodType.OAK, props); // the timber you see is the block entity's (any wood); this only picks sounds
		this.kind = kind;
		registerDefaultState(defaultBlockState().setValue(HINGE, DoorHingeSide.LEFT));
	}

	public Kind kind() {
		return kind;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HINGE);
	}

	// ---- who passes ----------------------------------------------------------------------------------------

	/** Animals part-way through a gate, so they can finish crossing once past its middle. */
	private record Crossing(BlockPos pos, long until) {}

	private static final java.util.Map<Entity, Crossing> CROSSING = new java.util.WeakHashMap<>();

	/**
	 * May this entity pass the gate at {@code pos}? Animals of its age that the frames of either half allow, and only one
	 * way (owner, 2026-12-12): from behind the gate towards the side it swings to ({@code facing}). An animal behind the
	 * gate's middle may go; one that has started across may finish; one in front is turned back.
	 */
	public boolean allows(BlockGetter level, BlockPos pos, Entity entity) {
		if (!(entity instanceof Animal a) || a.isBaby() != (kind == Kind.BABY)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() != this) {
			return false;
		}
		Direction f = state.getValue(FACING);
		double ahead = (a.getX() - (pos.getX() + 0.5)) * f.getStepX() + (a.getZ() - (pos.getZ() + 0.5)) * f.getStepZ();
		long now = a.level().getGameTime();
		if (ahead >= 0) {
			Crossing c = CROSSING.get(a);
			if (c == null || now > c.until || c.pos.distManhattan(pos) > 1) {
				return false; // in front of the gate: this is the wrong way
			}
		} else if (ahead > -1.5) {
			CROSSING.put(a, new Crossing(pos.immutable(), now + 40)); // about to cross: may finish
		}
		boolean filtering = false;
		for (BlockPos p : isPaired(level, pos, state) ? new BlockPos[]{pos, partnerPos(pos, state)} : new BlockPos[]{pos}) {
			if (level.getBlockEntity(p) instanceof GateBlockEntity be) {
				if (be.frames().anyAllows(a)) {
					return true;
				}
				filtering |= be.frames().filtering();
			}
		}
		return !filtering;
	}

	/** Where a partner would stand: on the right of a LEFT gate, on the left of a RIGHT one (looking the way it opens). */
	public static BlockPos partnerPos(BlockPos pos, BlockState state) {
		Direction f = state.getValue(FACING);
		return pos.relative(state.getValue(HINGE) == DoorHingeSide.LEFT ? f.getClockWise() : f.getCounterClockWise());
	}

	/** Is there a matching gate (same kind, same facing, the other hinge) where this one's partner would stand? */
	public static boolean isPaired(BlockGetter level, BlockPos pos, BlockState state) {
		BlockState other = level.getBlockState(partnerPos(pos, state));
		return other.getBlock() == state.getBlock() && other.getValue(FACING) == state.getValue(FACING)
				&& other.getValue(HINGE) != state.getValue(HINGE);
	}

	// ---- placing (owner, 2026-12-12: single blocks placed like doors; two side by side open together) -----------

	/**
	 * Opens the way the player looks. The hinge goes on the side of the block that was clicked, unless a gate already
	 * stands beside it facing the same way: then it takes the other hinge so the two meet in the middle as a pair.
	 */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction facing = ctx.getHorizontalDirection();
		BlockPos pos = ctx.getClickedPos();
		Direction left = facing.getCounterClockWise(), right = facing.getClockWise();
		DoorHingeSide hinge;
		BlockState onLeft = ctx.getLevel().getBlockState(pos.relative(left)), onRight = ctx.getLevel().getBlockState(pos.relative(right));
		if (onLeft.is(this) && onLeft.getValue(FACING) == facing && onLeft.getValue(HINGE) == DoorHingeSide.LEFT) {
			hinge = DoorHingeSide.RIGHT; // meets the left-hung gate beside us
		} else if (onRight.is(this) && onRight.getValue(FACING) == facing && onRight.getValue(HINGE) == DoorHingeSide.RIGHT) {
			hinge = DoorHingeSide.LEFT;
		} else {
			net.minecraft.world.phys.Vec3 hit = ctx.getClickLocation();
			double across = (hit.x - (pos.getX() + 0.5)) * right.getStepX() + (hit.z - (pos.getZ() + 0.5)) * right.getStepZ();
			hinge = across > 0 ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;
		}
		return defaultBlockState().setValue(FACING, facing).setValue(HINGE, hinge)
				.setValue(OPEN, false).setValue(POWERED, false).setValue(IN_WALL, false);
	}

	/** Never "in a wall", never powered; a gate whose partner goes shuts. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
			BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		return state;
	}

	// ---- shapes --------------------------------------------------------------------------------------------

	private static final Map<Direction, VoxelShape> CLOSED = new EnumMap<>(Direction.class); // posts + leaves, fence height
	private static final Map<Direction, VoxelShape> CLOSED_OUTLINE = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> POST_LEFT = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> POST_RIGHT = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> OPEN_LEFT = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> OPEN_RIGHT = new EnumMap<>(Direction.class);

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
			CLOSED_OUTLINE.put(f, box(f, 0, 0, 6, 16, 16, 10)); // as thick as a fence gate's, easy to click
			OPEN_LEFT.put(f, Shapes.or(box(f, 14, 0, 6, 16, 16, 10), box(f, 12, 0, 6, 14, 16, 16))); // post + swung panel
			OPEN_RIGHT.put(f, Shapes.or(box(f, 0, 0, 6, 2, 16, 10), box(f, 2, 0, 6, 4, 16, 16)));
			POST_LEFT.put(f, box(f, 14, 0, 6, 16, 16, 10)); // LEFT half: post on its east side when facing south
			POST_RIGHT.put(f, box(f, 0, 0, 6, 2, 16, 10));
		}
	}

	private static VoxelShape post(BlockState state) {
		return (state.getValue(HINGE) == DoorHingeSide.LEFT ? POST_LEFT : POST_RIGHT).get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		if (!state.getValue(OPEN)) {
			return CLOSED_OUTLINE.get(state.getValue(FACING));
		}
		return (state.getValue(HINGE) == DoorHingeSide.LEFT ? OPEN_LEFT : OPEN_RIGHT).get(state.getValue(FACING));
	}

	/**
	 * Allowed animals pass freely. Other entities (players included) meet a fence-height gate, open or not. With no
	 * entity (vanilla's walking code asks so, to decide whether to jump), an open gate is clear: otherwise animals let
	 * through would keep trying to jump it.
	 */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		if (ctx instanceof EntityCollisionContext ec && ec.getEntity() != null) {
			if (ec.getEntity() instanceof Player && state.getValue(OPEN) && level.getBlockEntity(pos) instanceof GateBlockEntity be && be.playerOpen()) {
				return post(state); // held open by a player: players walk through (past its post)
			}
			return allows(level, pos, ec.getEntity()) ? Shapes.empty() : CLOSED.get(state.getValue(FACING));
		}
		return state.getValue(OPEN) ? Shapes.empty() : CLOSED.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return post(state);
	}

	// ---- interaction: frames as on troughs; a player opens and shuts it by hand --------------------------------

	/**
	 * Frames first (take an item out, sneak to take an empty frame off); otherwise a player opens or shuts the gate (a
	 * pair together), to try its direction and walk through (owner, 2026-12-12). A gate a player opened stays open until
	 * a player shuts it; animals still pass only as the gate allows.
	 */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		InteractionResult r = Frames.useEmptyHand(level, pos, player, hit.getDirection());
		if (r != null) {
			return r;
		}
		if (level instanceof ServerLevel sl) {
			boolean open = !state.getValue(OPEN);
			for (BlockPos p : isPaired(level, pos, state) ? new BlockPos[]{pos, partnerPos(pos, state)} : new BlockPos[]{pos}) {
				if (level.getBlockEntity(p) instanceof GateBlockEntity be) {
					be.setPlayerOpen(open);
				}
			}
			setOpen(sl, pos, state, open);
		}
		return InteractionResult.SUCCESS;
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
		if (state.hasProperty(FlapGateBlock.HALF) && state.getValue(FlapGateBlock.HALF) != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
			return false;
		}
		return !state.getValue(OPEN) && face.getAxis().isHorizontal() && face.getAxis() == state.getValue(FACING).getAxis();
	}

	// ---- opening -------------------------------------------------------------------------------------------

	/** Does this block's entity run the gate (open / shut it)? A gate's own; the flap's lower half. */
	boolean runsTick(BlockState state) {
		return true;
	}

	/** Open both halves (with the gate sound) or shut them. Called by the LEFT half's block entity. */
	void setOpen(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
		if (state.getValue(OPEN) == open) {
			return;
		}
		level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
		BlockPos other = partnerPos(pos, state);
		BlockState os = level.getBlockState(other);
		if (isPaired(level, pos, state)) {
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
		return level.isClientSide() ? null
				: type == ModBlockEntities.GATE ? (l, p, s, be) -> ((GateBlockEntity) be).serverTick((ServerLevel) l, p, s) : null;
	}
}
