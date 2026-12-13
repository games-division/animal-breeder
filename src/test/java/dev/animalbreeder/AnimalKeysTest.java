// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The key items of README's "Animals, key items and food" table. */
class AnimalKeysTest {
	@BeforeAll
	static void load() {
		TestGame.load();
	}

	/** README: key item per animal, in the table's order. */
	private static Map<Item, EntityType<?>> readme() {
		Map<Item, EntityType<?>> m = new LinkedHashMap<>();
		m.put(Items.WHEAT, EntityTypes.COW);
		m.put(Items.RED_MUSHROOM, EntityTypes.MOOSHROOM);
		m.put(Items.WOOL.white(), EntityTypes.SHEEP);
		m.put(Items.GOAT_HORN, EntityTypes.GOAT);
		m.put(Items.POTATO, EntityTypes.PIG);
		m.put(Items.DANDELION, EntityTypes.RABBIT);
		m.put(Items.WHEAT_SEEDS, EntityTypes.CHICKEN);
		m.put(Items.GOLDEN_CARROT, EntityTypes.HORSE);
		m.put(Items.CHEST, EntityTypes.DONKEY);
		m.put(Items.HAY_BLOCK, EntityTypes.LLAMA);
		m.put(Items.BONE, EntityTypes.WOLF);
		m.put(Items.COD, EntityTypes.CAT);
		m.put(Items.SALMON, EntityTypes.OCELOT);
		m.put(Items.CACTUS, EntityTypes.CAMEL);
		m.put(Items.TORCHFLOWER_SEEDS, EntityTypes.SNIFFER);
		m.put(Items.SEAGRASS, EntityTypes.TURTLE);
		m.put(Items.SLIME_BALL, EntityTypes.FROG);
		m.put(Items.TROPICAL_FISH_BUCKET, EntityTypes.AXOLOTL);
		m.put(Items.HONEYCOMB, EntityTypes.BEE);
		m.put(Items.SWEET_BERRIES, EntityTypes.FOX);
		m.put(Items.BAMBOO, EntityTypes.PANDA);
		m.put(Items.WARPED_FUNGUS, EntityTypes.STRIDER);
		m.put(Items.CRIMSON_FUNGUS, EntityTypes.HOGLIN);
		m.put(Items.SPIDER_EYE, EntityTypes.ARMADILLO);
		m.put(Items.NAUTILUS_SHELL, EntityTypes.NAUTILUS);
		return m;
	}

	@Test
	void everyKeyInTheReadmeTableMeansJustItsAnimal() {
		readme().forEach((item, type) -> {
			List<EntityType<?>> animals = AnimalKeys.animalsFor(item);
			assertTrue(animals.contains(type), item + " should be the key for " + type);
			for (EntityType<?> t : animals) {
				assertTrue(t == type || (type == EntityTypes.LLAMA && t == EntityTypes.TRADER_LLAMA), item + " also keys " + t);
			}
		});
	}

	@Test
	void theTableHasNoOtherKeys() {
		assertEquals(readme().keySet(), AnimalKeys.KEYS.keySet());
	}

	@Test
	void hayBaleCoversTraderLlamasToo() {
		assertEquals(List.of(EntityTypes.LLAMA, EntityTypes.TRADER_LLAMA), AnimalKeys.animalsFor(Items.HAY_BLOCK));
	}

	@Test
	void anyWoolIsTheSheepKey() {
		assertEquals(16, Items.WOOL.asList().size());
		for (Item wool : Items.WOOL.asList()) {
			assertEquals(List.of(EntityTypes.SHEEP), AnimalKeys.animalsFor(wool), wool.toString());
		}
	}

	@Test
	void everyAnimalHasExactlyOneKey() {
		List<EntityType<?>> all = new ArrayList<>();
		AnimalKeys.KEYS.values().forEach(all::addAll);
		Set<EntityType<?>> unique = new HashSet<>(all);
		assertEquals(all.size(), unique.size(), "an animal is keyed by two items: " + all);
		assertEquals(26, unique.size()); // the README's 25 rows, the llama row covering trader llamas
	}

	@Test
	void otherItemsAreNotKeys() {
		for (Item item : new Item[] {Items.CARROT, Items.BEETROOT, Items.GOLDEN_APPLE, Items.MELON_SEEDS, Items.BEEF, Items.DIRT, Items.AIR}) {
			assertTrue(AnimalKeys.animalsFor(item).isEmpty(), item + " is not a key");
		}
		assertTrue(AnimalKeys.animalsFor(ItemStack.EMPTY).isEmpty());
	}
}
