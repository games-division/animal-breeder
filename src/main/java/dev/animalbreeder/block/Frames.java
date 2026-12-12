// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.AnimalKeys;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Frames fitted to a block's horizontal faces (troughs and gates), each holding one item that filters which animals the
 * block serves (owner, 2026-12-12: each frame is its own filter). Indexed by {@link Direction#get2DDataValue()}.
 */
public final class Frames {
	/** A block entity that can carry frames. */
	public interface Holder {
		Frames frames();

		/** Can a frame go on this face of a block in this state? */
		boolean canFrame(BlockState state, Direction face);

		/** Save and tell clients (frames are drawn by the renderer). */
		void framesChanged();
	}

	private final boolean[] framed = new boolean[4];
	private final ItemStack[] items = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};

	public boolean has(Direction face) {
		return face.getAxis().isHorizontal() && framed[face.get2DDataValue()];
	}

	/** The item in the frame on this face (empty if none). A copy. */
	public ItemStack item(Direction face) {
		return has(face) ? items[face.get2DDataValue()].copy() : ItemStack.EMPTY;
	}

	public void set(Direction face, boolean on) {
		int i = face.get2DDataValue();
		framed[i] = on;
		if (!on) {
			items[i] = ItemStack.EMPTY;
		}
	}

	public void setItem(Direction face, ItemStack stack) {
		items[face.get2DDataValue()] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
	}

	/** True if any frame holds an item (then only animals some frame allows pass). */
	public boolean filtering() {
		for (int i = 0; i < 4; i++) {
			if (framed[i] && !items[i].isEmpty()) {
				return true;
			}
		}
		return false;
	}

	/** Does some frame's item allow this animal: its key item, or an item that isn't a key and the animal eats? */
	public boolean anyAllows(Animal a) {
		for (int i = 0; i < 4; i++) {
			ItemStack f = framed[i] ? items[i] : ItemStack.EMPTY;
			if (!f.isEmpty() && matches(a, f)) {
				return true;
			}
		}
		return false;
	}

	public static boolean matches(Animal a, ItemStack f) {
		List<EntityType<?>> keyed = AnimalKeys.animalsFor(f);
		return keyed.isEmpty() ? FeederBlockEntity.breedsOn(a, f) : keyed.contains(a.getType());
	}

	/** Drop the frame on this face and its item. */
	public void drop(Level level, BlockPos pos, Direction face) {
		int i = face.get2DDataValue();
		if (!framed[i]) {
			return;
		}
		Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(Items.ITEM_FRAME));
		if (!items[i].isEmpty()) {
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, items[i]);
		}
		framed[i] = false;
		items[i] = ItemStack.EMPTY;
	}

	public void dropAll(Level level, BlockPos pos) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			drop(level, pos, d);
		}
	}

	// ---- saving and client sync ----------------------------------------------------------------------------

	public void save(ValueOutput out) {
		int mask = 0;
		for (int i = 0; i < 4; i++) {
			if (framed[i]) {
				mask |= 1 << i;
				if (!items[i].isEmpty()) {
					out.store("frame_" + i, ItemStack.CODEC, items[i]);
				}
			}
		}
		out.putInt("frames", mask);
	}

	/** Reads a save, or the client update tag ({@link #writeSync}). */
	public void load(ValueInput in) {
		int mask = in.getIntOr("frames", 0);
		for (int i = 0; i < 4; i++) {
			final int k = i;
			framed[i] = (mask >> i & 1) == 1;
			items[i] = in.read("frame_" + i, ItemStack.CODEC)
					.or(() -> in.read("frame_item_" + k, BuiltInRegistries.ITEM.byNameCodec()).map(ItemStack::new))
					.orElse(ItemStack.EMPTY);
		}
	}

	/** Clients get the frames and their items' ids (to draw them). */
	public void writeSync(CompoundTag tag) {
		int mask = 0;
		for (int i = 0; i < 4; i++) {
			if (framed[i]) {
				mask |= 1 << i;
				if (!items[i].isEmpty()) {
					tag.putString("frame_item_" + i, BuiltInRegistries.ITEM.getKey(items[i].getItem()).toString());
				}
			}
		}
		tag.putInt("frames", mask);
	}

	// ---- player interaction (shared by troughs and gates) --------------------------------------------------

	/** Sneak + right-click with an item frame: fit a frame on that face (or refuse, so no vanilla frame hangs there). */
	public static InteractionResult fit(Level level, BlockPos pos, Player player, ItemStack stack, Direction face) {
		BlockState state = level.getBlockState(pos);
		if (!(level.getBlockEntity(pos) instanceof Holder h) || !h.canFrame(state, face) || h.frames().has(face)) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			h.frames().set(face, true);
			h.framesChanged();
			stack.consume(1, player);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
		}
		return InteractionResult.SUCCESS;
	}

	/** An item on an empty frame goes in (one of it). Null if the click isn't on an empty frame. */
	public static InteractionResult useItem(Level level, BlockPos pos, Player player, ItemStack stack, Direction face) {
		if (!(level.getBlockEntity(pos) instanceof Holder h) || !h.frames().has(face) || !h.frames().item(face).isEmpty()) {
			return null;
		}
		if (!level.isClientSide()) {
			h.frames().setItem(face, stack);
			h.framesChanged();
			stack.consume(1, player);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Hitting a frame (left-click) knocks it like a vanilla item frame instead of breaking the block: the item comes out
	 * first, then the frame. In creative nothing drops. Null if there's no frame on that face.
	 */
	public static InteractionResult hit(Level level, BlockPos pos, Player player, Direction face) {
		if (!(level.getBlockEntity(pos) instanceof Holder h) || !h.frames().has(face)) {
			return null;
		}
		if (!level.isClientSide()) {
			ItemStack item = h.frames().item(face);
			ItemStack drop;
			if (!item.isEmpty()) {
				h.frames().setItem(face, ItemStack.EMPTY);
				drop = item;
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
			} else {
				h.frames().set(face, false);
				drop = new ItemStack(Items.ITEM_FRAME);
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
			}
			h.framesChanged();
			if (!player.isCreative()) {
				Containers.dropItemStack(level, pos.getX() + 0.5 + face.getStepX() * 0.6, pos.getY() + 0.5, pos.getZ() + 0.5 + face.getStepZ() * 0.6, drop);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Empty hand on a frame: take its item out; on an empty frame, sneak to take the frame off. Null if the click isn't
	 * one of those.
	 */
	public static InteractionResult useEmptyHand(Level level, BlockPos pos, Player player, Direction face) {
		if (!(level.getBlockEntity(pos) instanceof Holder h) || !h.frames().has(face)) {
			return null;
		}
		ItemStack out = h.frames().item(face);
		if (out.isEmpty() && !player.isSecondaryUseActive()) {
			return null;
		}
		if (!level.isClientSide()) {
			if (out.isEmpty()) {
				out = new ItemStack(Items.ITEM_FRAME);
				h.frames().set(face, false);
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
			} else {
				h.frames().setItem(face, ItemStack.EMPTY);
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
			}
			h.framesChanged();
			if (!player.addItem(out)) {
				Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, out);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
