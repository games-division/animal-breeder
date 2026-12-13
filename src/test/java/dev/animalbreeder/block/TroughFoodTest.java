// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.animalbreeder.Mobs;
import dev.animalbreeder.TestGame;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.nautilus.Nautilus;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** "Food in the trough" in README's animal table ({@link FeederBlockEntity#breedsOn}). */
class TroughFoodTest {
	@BeforeAll
	static void load() {
		TestGame.load();
	}

	private static void eats(Class<? extends Animal> cls, EntityType<?> type, Item... foods) {
		Animal a = Mobs.adult(cls, type, null); // grown and tamed, as the trough feeds them
		for (Item f : foods) {
			assertTrue(FeederBlockEntity.breedsOn(a, new ItemStack(f)), type + " should eat " + f);
		}
	}

	private static void refuses(Class<? extends Animal> cls, EntityType<?> type, Item... foods) {
		Animal a = Mobs.adult(cls, type, null); // grown and tamed, as the trough feeds them
		for (Item f : foods) {
			assertFalse(FeederBlockEntity.breedsOn(a, new ItemStack(f)), type + " shouldn't eat " + f);
		}
	}

	@Test
	void farmAnimals() {
		eats(Cow.class, EntityTypes.COW, Items.WHEAT);
		eats(MushroomCow.class, EntityTypes.MOOSHROOM, Items.WHEAT);
		eats(Sheep.class, EntityTypes.SHEEP, Items.WHEAT);
		eats(Goat.class, EntityTypes.GOAT, Items.WHEAT);
		eats(Pig.class, EntityTypes.PIG, Items.CARROT, Items.POTATO, Items.BEETROOT);
		eats(Rabbit.class, EntityTypes.RABBIT, Items.CARROT, Items.GOLDEN_CARROT, Items.DANDELION);
		eats(Chicken.class, EntityTypes.CHICKEN, Items.WHEAT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS, Items.BEETROOT_SEEDS,
				Items.TORCHFLOWER_SEEDS, Items.PITCHER_POD);
		refuses(Cow.class, EntityTypes.COW, Items.CARROT, Items.WHEAT_SEEDS, Items.HAY_BLOCK);
		refuses(Pig.class, EntityTypes.PIG, Items.WHEAT);
		refuses(Chicken.class, EntityTypes.CHICKEN, Items.WHEAT);
	}

	@Test
	void horsesAndDonkeysEatGoldenFood() {
		for (var e : new Object[][] {{Horse.class, EntityTypes.HORSE}, {Donkey.class, EntityTypes.DONKEY}}) {
			@SuppressWarnings("unchecked") Class<? extends Animal> cls = (Class<? extends Animal>) e[0];
			eats(cls, (EntityType<?>) e[1], Items.GOLDEN_APPLE, Items.GOLDEN_CARROT);
			refuses(cls, (EntityType<?>) e[1], Items.WHEAT, Items.HAY_BLOCK, Items.APPLE, Items.CARROT);
		}
	}

	@Test
	void llamasEatHayBales() {
		eats(Llama.class, EntityTypes.LLAMA, Items.HAY_BLOCK);
		eats(TraderLlama.class, EntityTypes.TRADER_LLAMA, Items.HAY_BLOCK);
		refuses(Llama.class, EntityTypes.LLAMA, Items.WHEAT, Items.GOLDEN_CARROT);
	}

	@Test
	void camelsEatCactusNotGoldenFood() {
		eats(Camel.class, EntityTypes.CAMEL, Items.CACTUS);
		refuses(Camel.class, EntityTypes.CAMEL, Items.GOLDEN_APPLE, Items.GOLDEN_CARROT);
	}

	@Test
	void petsAndWildAnimals() {
		eats(Wolf.class, EntityTypes.WOLF, Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.ROTTEN_FLESH, Items.COOKED_MUTTON);
		refuses(Wolf.class, EntityTypes.WOLF, Items.BONE);
		eats(Cat.class, EntityTypes.CAT, Items.COD, Items.SALMON);
		eats(Ocelot.class, EntityTypes.OCELOT, Items.COD, Items.SALMON);
		eats(Fox.class, EntityTypes.FOX, Items.SWEET_BERRIES, Items.GLOW_BERRIES);
		eats(Panda.class, EntityTypes.PANDA, Items.BAMBOO);
		eats(Bee.class, EntityTypes.BEE, Items.DANDELION, Items.POPPY, Items.CORNFLOWER, Items.SUNFLOWER);
		refuses(Bee.class, EntityTypes.BEE, Items.HONEYCOMB);
		eats(Armadillo.class, EntityTypes.ARMADILLO, Items.SPIDER_EYE);
		eats(Nautilus.class, EntityTypes.NAUTILUS, Items.COD, Items.SALMON);
	}

	@Test
	void odderAnimals() {
		eats(Sniffer.class, EntityTypes.SNIFFER, Items.TORCHFLOWER_SEEDS);
		eats(Turtle.class, EntityTypes.TURTLE, Items.SEAGRASS);
		eats(Frog.class, EntityTypes.FROG, Items.SLIME_BALL);
		eats(Axolotl.class, EntityTypes.AXOLOTL, Items.TROPICAL_FISH_BUCKET);
		refuses(Axolotl.class, EntityTypes.AXOLOTL, Items.WATER_BUCKET);
		eats(Strider.class, EntityTypes.STRIDER, Items.WARPED_FUNGUS);
		eats(Hoglin.class, EntityTypes.HOGLIN, Items.CRIMSON_FUNGUS);
	}
}
