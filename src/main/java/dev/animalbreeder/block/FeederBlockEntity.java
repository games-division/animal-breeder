// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.AnimalKeys;
import dev.animalbreeder.registry.ModBlockEntities;
import dev.animalbreeder.registry.ModComponents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Breeder's and Nursery's food store (27 slots, like a barrel) and feeding. Once a second it looks for animals
 * within 8 blocks that it can feed, walks them to the trough and feeds them one item:
 * <ul>
 * <li>Breeder: adults ready to breed (not cooling down, not in love; tamed if vanilla needs it) go into love mode. Only
 * while there are fewer than 16 of that kind in the area, and only when at least two of a kind can pair up (an animal
 * already in love counts), so no food goes on an animal with nobody to breed with. A Filtered Breeder feeds only
 * the animals its frame allows.</li>
 * <li>Nursery: babies eat and grow up faster (vanilla: each feeding takes 10% off the time left).</li>
 * </ul>
 */
public class FeederBlockEntity extends RandomizableContainerBlockEntity {
	public static final int SIZE = 27;
	public static final int RANGE = 8;
	public static final int CAP = 16;
	private static final double REACH = 2.0; // horizontal distance from the trough's centre at which an animal can eat
	private static final int STEER_EVERY = 20;

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int timer;
	/** Nursery: when each baby last ate (game time), so it eats at most once every {@link #NURSERY_PACE} ticks. */
	private final Map<java.util.UUID, Long> lastFed = new HashMap<>();
	/** Nursery: ticks between feeds for one baby. */
	public static final int NURSERY_PACE = 100;
	/** Nursery: feed only while a baby has more than half its growing left (vanilla babies start at -24000). */
	public static final int NURSERY_STOP_AGE = -12000;

	public FeederBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FEEDER, pos, state);
	}

	public FeederBlock.Kind kind() {
		return getBlockState().getBlock() instanceof FeederBlock fb ? fb.kind() : FeederBlock.Kind.BREEDER;
	}

	// ---- feeding --------------------------------------------------------------------------------------------

	public static void serverTick(Level level, BlockPos pos, BlockState state, FeederBlockEntity be) {
		if (++be.timer % 10 != 0 || !(level instanceof ServerLevel sl)) {
			return; // twice a second: close animals eat, far ones are steered every second
		}
		be.dropFramesOnJoinedEnds(sl);
		be.feed(sl, pos, be.timer % STEER_EVERY == 0);
	}

	private void feed(ServerLevel level, BlockPos pos, boolean steer) {
		if (getBlockState().getValue(FeederBlock.NEG)) {
			return; // the positive half of a pair: the negative half feeds for both
		}
		FeederBlockEntity partner = partner();
		net.minecraft.world.Container food = partner == null ? this : new net.minecraft.world.CompoundContainer(this, partner);
		if (food.isEmpty()) {
			return;
		}
		List<BlockPos> pieces = partner == null ? List.of(pos) : List.of(pos, partner.getBlockPos());
		AABB area = new AABB(pos).minmax(new AABB(pieces.get(pieces.size() - 1))).inflate(RANGE, 4, RANGE);
		List<Animal> animals = level.getEntitiesOfClass(Animal.class, area, Animal::isAlive);
		boolean nursery = kind() == FeederBlock.Kind.NURSERY;
		if (nursery && lastFed.size() > 64) {
			lastFed.values().removeIf(t -> level.getGameTime() - t > NURSERY_PACE); // forget babies long since fed
		}

		Map<EntityType<?>, Integer> count = new HashMap<>();
		Map<EntityType<?>, Integer> pairable = new HashMap<>(); // ready to be fed + already in love
		for (Animal a : animals) {
			count.merge(a.getType(), 1, Integer::sum);
			if (!nursery && (a.isInLove() || (readyToBreed(a) && foodSlot(a, food) >= 0))) {
				pairable.merge(a.getType(), 1, Integer::sum);
			}
		}

		for (Animal a : animals) {
			if (!allows(a, partner)) {
				continue;
			}
			if (nursery) {
				// Only to about half grown (owner, 2026-12-12); the rest of the growing is natural. One feed per baby every 5 s.
				if (!a.isBaby() || a.getAge() > NURSERY_STOP_AGE
						|| level.getGameTime() - lastFed.getOrDefault(a.getUUID(), Long.MIN_VALUE / 2) < NURSERY_PACE) {
					continue;
				}
			} else if (!readyToBreed(a) || count.get(a.getType()) >= CAP || pairable.getOrDefault(a.getType(), 0) < 2) {
				continue;
			}
			int slot = foodSlot(a, food);
			if (slot < 0) {
				continue;
			}
			BlockPos nearest = pieces.get(0);
			for (BlockPos p : pieces) {
				if (a.distanceToSqr(Vec3.atBottomCenterOf(p)) < a.distanceToSqr(Vec3.atBottomCenterOf(nearest))) {
					nearest = p;
				}
			}
			Vec3 centre = Vec3.atBottomCenterOf(nearest);
			double dx = a.getX() - centre.x, dz = a.getZ() - centre.z;
			if (dx * dx + dz * dz <= REACH * REACH && Math.abs(a.getY() - centre.y) <= 1.5) {
				eat(level, a, food, slot, nursery);
				if (nursery) {
					lastFed.put(a.getUUID(), level.getGameTime());
				}
			} else if (steer) {
				steer(a, nearest);
			}
		}
	}

	/** Adult, not cooling down, not in love, and tamed if vanilla breeding needs it. */
	private static boolean readyToBreed(Animal a) {
		if (a.isBaby() || a.getAge() != 0 || !a.canFallInLove()) {
			return false;
		}
		if (a instanceof TamableAnimal t && !t.isTame()) {
			return false;
		}
		return !(a instanceof AbstractHorse h) || h.getType() == EntityTypes.CAMEL || h.isTamed();
	}

	/** The first slot holding food this animal breeds on (Breeder) or eats (Nursery), or -1. */
	private static int foodSlot(Animal a, net.minecraft.world.Container food) {
		for (int i = 0; i < food.getContainerSize(); i++) {
			ItemStack s = food.getItem(i);
			if (!s.isEmpty() && breedsOn(a, s)) {
				return i;
			}
		}
		return -1;
	}

	/** Horses and donkeys breed on golden food, llamas on hay bales; the rest on their vanilla food. */
	private static boolean breedsOn(Animal a, ItemStack s) {
		EntityType<?> t = a.getType();
		if (t == EntityTypes.LLAMA || t == EntityTypes.TRADER_LLAMA) {
			return s.is(Items.HAY_BLOCK);
		}
		if (a instanceof AbstractHorse && t != EntityTypes.CAMEL) {
			return s.is(Items.GOLDEN_CARROT) || s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE);
		}
		return a.isFood(s);
	}

	private void eat(ServerLevel level, Animal a, net.minecraft.world.Container food, int slot, boolean nursery) {
		ItemStack s = food.getItem(slot);
		boolean bucket = s.is(Items.TROPICAL_FISH_BUCKET); // axolotl food: the bucket comes back with water
		s.shrink(1);
		if (bucket) {
			if (s.isEmpty()) {
				food.setItem(slot, new ItemStack(Items.WATER_BUCKET));
			} else {
				net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5,
						new ItemStack(Items.WATER_BUCKET));
			}
		}
		if (nursery) {
			a.ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-a.getAge()), true);
		} else {
			a.setInLove(null);
		}
		a.getNavigation().stop();
		level.playSound(null, a.getX(), a.getY(), a.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.5f, 1.0f);
		food.setChanged();
	}

	/** Walk the animal to the trough: navigation for goal-driven animals, a walk target for brain-driven ones. */
	private static void steer(Animal a, BlockPos pos) {
		if (a.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
			a.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos, 1.0f, 1));
		}
		Path path = a.getNavigation().createPath(pos, 1);
		if (path != null) {
			a.getNavigation().moveTo(path, 1.0);
		}
	}

	// ---- fill level (drawn in the trough, like a composter's) ----------------------------------------------

	/** 0 empty, 1..4 how full (a pair shows the fill of both halves together). Synced to clients. */
	private int fill;

	public int fill() {
		return fill;
	}

	/** Comparator-style: 1 = a few items, 4 = nearly full. */
	private int computeFill() {
		FeederBlockEntity partner = partner();
		net.minecraft.world.Container food = partner == null ? this : new net.minecraft.world.CompoundContainer(this, partner);
		int signal = AbstractContainerMenu.getRedstoneSignalFromContainer(food);
		return signal == 0 ? 0 : 1 + Math.min(3, (signal - 1) / 4);
	}

	/** Re-work the fill of this trough and its partner, telling clients if it changed. */
	public void refreshFill() {
		if (level == null || level.isClientSide()) {
			return;
		}
		FeederBlockEntity partner = partner();
		for (FeederBlockEntity half : partner == null ? List.of(this) : List.of(this, partner)) {
			int f = half.computeFill();
			if (f != half.fill) {
				half.fill = f;
				level.sendBlockUpdated(half.worldPosition, half.getBlockState(), half.getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
			}
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		refreshFill();
	}

	// ---- status (shown when the trough is opened) ----------------------------------------------------------

	/** One line on how feeding is going, per kind of animal nearby that this trough has food for and may feed. */
	public Component status(ServerLevel level) {
		FeederBlockEntity first = getBlockState().getValue(FeederBlock.NEG) && partner() != null ? partner() : this;
		FeederBlockEntity partner = first.partner();
		net.minecraft.world.Container food = partner == null ? first : new net.minecraft.world.CompoundContainer(first, partner);
		if (food.isEmpty()) {
			return Component.translatable("status.animal_breeder.empty");
		}
		BlockPos far = partner == null ? first.getBlockPos() : partner.getBlockPos();
		AABB area = new AABB(first.getBlockPos()).minmax(new AABB(far)).inflate(RANGE, 4, RANGE);
		boolean nursery = kind() == FeederBlock.Kind.NURSERY;
		Map<EntityType<?>, int[]> stats = new java.util.LinkedHashMap<>(); // total, ready, resting, young
		for (Animal a : level.getEntitiesOfClass(Animal.class, area, Animal::isAlive)) {
			if (!first.allows(a, partner) || foodSlot(a, food) < 0) {
				continue;
			}
			int[] st = stats.computeIfAbsent(a.getType(), t -> new int[4]);
			st[0]++;
			if (a.isBaby()) {
				st[3]++;
			} else if (readyToBreed(a) || a.isInLove()) {
				st[1]++;
			} else {
				st[2]++;
			}
		}
		if (stats.isEmpty()) {
			return Component.translatable("status.animal_breeder.none");
		}
		net.minecraft.network.chat.MutableComponent line = Component.empty();
		for (Map.Entry<EntityType<?>, int[]> e : stats.entrySet()) {
			int[] st = e.getValue();
			if (!line.getSiblings().isEmpty()) {
				line.append(" | ");
			}
			String key = nursery ? "status.animal_breeder.nursery" : st[0] >= CAP ? "status.animal_breeder.full" : "status.animal_breeder.breeder";
			line.append(Component.translatable(key, e.getKey().getDescription(), st[0], st[1], st[2], st[3], CAP));
		}
		return line;
	}

	// ---- pairs ----------------------------------------------------------------------------------------------

	/** The other half of a joined trough (both halves pointing at each other), or null. */
	public FeederBlockEntity partner() {
		if (level == null) {
			return null;
		}
		net.minecraft.core.Direction d = FeederBlock.partnerDir(getBlockState());
		if (d == null) {
			return null;
		}
		BlockPos p = worldPosition.relative(d);
		BlockState other = level.getBlockState(p);
		return other.is(getBlockState().getBlock()) && FeederBlock.partnerDir(other) == d.getOpposite()
				&& level.getBlockEntity(p) instanceof FeederBlockEntity be ? be : null;
	}

	/** What opening this trough shows: itself, or both halves of a pair as one 54-slot trough (negative half first). */
	public net.minecraft.world.MenuProvider menuProvider() {
		FeederBlockEntity partner = partner();
		if (partner == null) {
			return this;
		}
		boolean first = getBlockState().getValue(FeederBlock.POS);
		net.minecraft.world.Container both = first ? new net.minecraft.world.CompoundContainer(this, partner)
				: new net.minecraft.world.CompoundContainer(partner, this);
		return new net.minecraft.world.SimpleMenuProvider((id, inv, player) -> ChestMenu.sixRows(id, inv, both), getDisplayName());
	}

	// ---- frames (each a filter), container, saving --------------------------------------------------------

	/** Frames fitted to the trough's faces, by {@link Direction#get2DDataValue()} (owner, 2026-12-12: one per face). */
	private final boolean[] framed = new boolean[4];
	private final ItemStack[] frameItems = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};

	/** Can a frame go on this face: a long side, or an end that isn't joined to another trough? */
	public static boolean canFrame(BlockState state, Direction face) {
		if (!face.getAxis().isHorizontal()) {
			return false;
		}
		if (face.getAxis() != state.getValue(FeederBlock.AXIS)) {
			return true;
		}
		return !state.getValue(face.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? FeederBlock.NEG : FeederBlock.POS);
	}

	public boolean hasFrame(Direction face) {
		return face.getAxis().isHorizontal() && framed[face.get2DDataValue()];
	}

	/** The item in the frame on this face (empty if none). A copy. */
	public ItemStack frameItem(Direction face) {
		return hasFrame(face) ? frameItems[face.get2DDataValue()].copy() : ItemStack.EMPTY;
	}

	public void setFrame(Direction face, boolean on) {
		int i = face.get2DDataValue();
		framed[i] = on;
		if (!on) {
			frameItems[i] = ItemStack.EMPTY;
		}
		framesChanged();
	}

	public void setFrameItem(Direction face, ItemStack stack) {
		frameItems[face.get2DDataValue()] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		framesChanged();
	}

	private void framesChanged() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
	}

	/** An end that has been joined loses its frame (and item): drop them. */
	private void dropFramesOnJoinedEnds(ServerLevel level) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (hasFrame(d) && !canFrame(getBlockState(), d)) {
				dropFrame(level, worldPosition, d);
				framed[d.get2DDataValue()] = false;
				framesChanged();
			}
		}
	}

	private void dropFrame(Level level, BlockPos pos, Direction d) {
		int i = d.get2DDataValue();
		net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(Items.ITEM_FRAME));
		if (!frameItems[i].isEmpty()) {
			net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, frameItems[i]);
			frameItems[i] = ItemStack.EMPTY;
		}
	}

	/**
	 * May this trough feed animal {@code a}? Each frame is its own filter (owner, 2026-12-12): with no item in any frame
	 * (of either half of a pair), any animal; otherwise an animal one of them allows (its key item, or an item that
	 * isn't a key and the animal eats).
	 */
	private boolean allows(Animal a, FeederBlockEntity partner) {
		boolean any = false;
		for (FeederBlockEntity half : partner == null ? List.of(this) : List.of(this, partner)) {
			for (int i = 0; i < 4; i++) {
				ItemStack f = half.framed[i] ? half.frameItems[i] : ItemStack.EMPTY;
				if (f.isEmpty()) {
					continue;
				}
				any = true;
				List<EntityType<?>> keyed = AnimalKeys.animalsFor(f);
				if (keyed.isEmpty() ? breedsOn(a, f) : keyed.contains(a.getType())) {
					return true;
				}
			}
		}
		return !any;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				if (hasFrame(d)) {
					dropFrame(level, pos, d);
				}
			}
		}
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		if (!trySaveLootTable(out)) {
			ContainerHelper.saveAllItems(out, items);
		}
		int mask = 0;
		for (int i = 0; i < 4; i++) {
			if (framed[i]) {
				mask |= 1 << i;
				if (!frameItems[i].isEmpty()) {
					out.store("frame_" + i, ItemStack.CODEC, frameItems[i]);
				}
			}
		}
		out.putInt("frames", mask);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		if (!tryLoadLootTable(in)) {
			ContainerHelper.loadAllItems(in, items);
		}
		int mask = in.getIntOr("frames", 0);
		for (int i = 0; i < 4; i++) {
			final int k = i;
			framed[i] = (mask >> i & 1) == 1;
			frameItems[i] = in.read("frame_" + i, ItemStack.CODEC)
					.or(() -> in.read("frame_item_" + k, BuiltInRegistries.ITEM.byNameCodec()).map(ItemStack::new)) // client sync
					.orElse(ItemStack.EMPTY);
		}
		fill = in.getIntOr("fill", 0); // client: from the update tag
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> list) {
		items = list;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
		return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
	}

	/** Clients get the frames, their items and the fill (to draw them), not the food. */
	@Override
	public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		int mask = 0;
		for (int i = 0; i < 4; i++) {
			if (framed[i]) {
				mask |= 1 << i;
				if (!frameItems[i].isEmpty()) {
					tag.putString("frame_item_" + i, BuiltInRegistries.ITEM.getKey(frameItems[i].getItem()).toString());
				}
			}
		}
		tag.putInt("frames", mask);
		tag.putInt("fill", computeFill());
		return tag;
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return ChestMenu.threeRows(id, inventory, this);
	}
}
