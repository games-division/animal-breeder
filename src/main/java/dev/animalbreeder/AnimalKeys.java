// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Each breedable animal's key item (DESIGN.md §7): in a Breeder's recipe it makes a breeder for that animal only; in a
 * gate's slot it lets only that animal through. Every key is unique. Any wool counts as the sheep's key.
 */
public final class AnimalKeys {
	private AnimalKeys() {}

	/** Key item → the animal kinds it stands for (llama also covers trader llamas). In the design table's order. */
	public static final Map<Item, List<EntityType<?>>> KEYS = new LinkedHashMap<>();

	static {
		KEYS.put(Items.WHEAT, List.of(EntityTypes.COW));
		KEYS.put(Items.RED_MUSHROOM, List.of(EntityTypes.MOOSHROOM));
		KEYS.put(Items.WOOL.white(), List.of(EntityTypes.SHEEP));
		KEYS.put(Items.GOAT_HORN, List.of(EntityTypes.GOAT));
		KEYS.put(Items.POTATO, List.of(EntityTypes.PIG));
		KEYS.put(Items.DANDELION, List.of(EntityTypes.RABBIT));
		KEYS.put(Items.WHEAT_SEEDS, List.of(EntityTypes.CHICKEN));
		KEYS.put(Items.GOLDEN_CARROT, List.of(EntityTypes.HORSE));
		KEYS.put(Items.CHEST, List.of(EntityTypes.DONKEY));
		KEYS.put(Items.HAY_BLOCK, List.of(EntityTypes.LLAMA, EntityTypes.TRADER_LLAMA));
		KEYS.put(Items.BONE, List.of(EntityTypes.WOLF));
		KEYS.put(Items.COD, List.of(EntityTypes.CAT));
		KEYS.put(Items.SALMON, List.of(EntityTypes.OCELOT));
		KEYS.put(Items.CACTUS, List.of(EntityTypes.CAMEL));
		KEYS.put(Items.TORCHFLOWER_SEEDS, List.of(EntityTypes.SNIFFER));
		KEYS.put(Items.SEAGRASS, List.of(EntityTypes.TURTLE));
		KEYS.put(Items.SLIME_BALL, List.of(EntityTypes.FROG));
		KEYS.put(Items.TROPICAL_FISH_BUCKET, List.of(EntityTypes.AXOLOTL));
		KEYS.put(Items.HONEYCOMB, List.of(EntityTypes.BEE));
		KEYS.put(Items.SWEET_BERRIES, List.of(EntityTypes.FOX));
		KEYS.put(Items.BAMBOO, List.of(EntityTypes.PANDA));
		KEYS.put(Items.WARPED_FUNGUS, List.of(EntityTypes.STRIDER));
		KEYS.put(Items.CRIMSON_FUNGUS, List.of(EntityTypes.HOGLIN));
		KEYS.put(Items.SPIDER_EYE, List.of(EntityTypes.ARMADILLO));
		KEYS.put(Items.NAUTILUS_SHELL, List.of(EntityTypes.NAUTILUS));
	}

	/** The animal kinds this item is the key for (any wool: sheep), or an empty list if it isn't a key. */
	public static List<EntityType<?>> animalsFor(ItemStack stack) {
		if (stack.is(ItemTags.WOOL)) {
			return KEYS.get(Items.WOOL.white());
		}
		return KEYS.getOrDefault(stack.getItem(), List.of());
	}

	public static List<EntityType<?>> animalsFor(Item item) {
		return animalsFor(new ItemStack(item));
	}
}
