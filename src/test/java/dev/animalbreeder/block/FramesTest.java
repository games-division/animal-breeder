// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.animalbreeder.Mobs;
import dev.animalbreeder.TestGame;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** README "Frames: choosing which animals": what a framed item means, and each frame its own filter. */
class FramesTest {
	private static Animal cow, sheep, goat, pig, rabbit, chicken;

	@BeforeAll
	static void load() {
		TestGame.load();
		cow = Mobs.adult(Cow.class, EntityTypes.COW, null);
		sheep = Mobs.adult(Sheep.class, EntityTypes.SHEEP, null);
		goat = Mobs.adult(Goat.class, EntityTypes.GOAT, null);
		pig = Mobs.adult(Pig.class, EntityTypes.PIG, null);
		rabbit = Mobs.adult(Rabbit.class, EntityTypes.RABBIT, null);
		chicken = Mobs.adult(Chicken.class, EntityTypes.CHICKEN, null);
	}

	private static Frames framed(Direction face, Item item) {
		Frames f = new Frames();
		f.set(face, true);
		f.setItem(face, new ItemStack(item));
		return f;
	}

	@Test
	void aKeyItemMeansJustThatAnimal() {
		// Wheat is the cow's key: sheep and goats breed on wheat too, but aren't let in.
		assertTrue(Frames.matches(cow, new ItemStack(Items.WHEAT)));
		assertFalse(Frames.matches(sheep, new ItemStack(Items.WHEAT)));
		assertFalse(Frames.matches(goat, new ItemStack(Items.WHEAT)));
		assertTrue(Frames.matches(sheep, new ItemStack(Items.WOOL.lime())));
		assertTrue(Frames.matches(pig, new ItemStack(Items.POTATO)));
		assertFalse(Frames.matches(cow, new ItemStack(Items.POTATO)));
	}

	@Test
	void anyOtherItemMeansTheAnimalsThatBreedOnIt() {
		assertTrue(Frames.matches(pig, new ItemStack(Items.CARROT)));
		assertTrue(Frames.matches(rabbit, new ItemStack(Items.CARROT)));
		assertFalse(Frames.matches(cow, new ItemStack(Items.CARROT)));
		assertTrue(Frames.matches(chicken, new ItemStack(Items.MELON_SEEDS)));
		assertFalse(Frames.matches(cow, new ItemStack(Items.DIRT)));
	}

	@Test
	void noFrameOrAnEmptyFrameDoesNotFilter() {
		Frames f = new Frames();
		assertFalse(f.filtering());
		f.set(Direction.NORTH, true);
		assertTrue(f.has(Direction.NORTH));
		assertFalse(f.filtering());
		assertFalse(f.anyAllows(cow));
	}

	@Test
	void aFramedItemFilters() {
		Frames f = framed(Direction.SOUTH, Items.WHEAT);
		assertTrue(f.filtering());
		assertTrue(f.anyAllows(cow));
		assertFalse(f.anyAllows(pig));
	}

	@Test
	void eachFrameIsItsOwnFilter() {
		// README: wheat and potato: cows and pigs.
		Frames f = framed(Direction.NORTH, Items.WHEAT);
		f.set(Direction.SOUTH, true);
		f.setItem(Direction.SOUTH, new ItemStack(Items.POTATO));
		f.set(Direction.EAST, true); // an empty frame alongside changes nothing
		assertTrue(f.anyAllows(cow));
		assertTrue(f.anyAllows(pig));
		assertFalse(f.anyAllows(sheep));
		assertFalse(f.anyAllows(rabbit));
	}

	@Test
	void aFrameHoldsOneItem() {
		Frames f = framed(Direction.WEST, Items.WHEAT);
		f.setItem(Direction.WEST, new ItemStack(Items.WHEAT, 64));
		assertEquals(1, f.item(Direction.WEST).getCount());
	}

	@Test
	void takingTheFrameOffDropsItsFilter() {
		Frames f = framed(Direction.WEST, Items.WHEAT);
		f.set(Direction.WEST, false);
		assertFalse(f.has(Direction.WEST));
		assertTrue(f.item(Direction.WEST).isEmpty());
		assertFalse(f.filtering());
		f.set(Direction.WEST, true); // a new frame there starts empty
		assertTrue(f.item(Direction.WEST).isEmpty());
	}

	@Test
	void takingTheItemOutLeavesAnEmptyFrame() {
		Frames f = framed(Direction.EAST, Items.WHEAT);
		f.setItem(Direction.EAST, ItemStack.EMPTY);
		assertTrue(f.has(Direction.EAST));
		assertFalse(f.filtering());
	}

	@Test
	void framesAreOnlyOnHorizontalFaces() {
		Frames f = new Frames();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			f.set(d, true);
		}
		assertFalse(f.has(Direction.UP));
		assertFalse(f.has(Direction.DOWN));
	}
}
