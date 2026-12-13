// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import dev.animalbreeder.Mobs;
import dev.animalbreeder.TestGame;
import dev.animalbreeder.ai.FeedGoal;
import dev.animalbreeder.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** README "Nursery Trough rules". */
class NurseryTroughTest {
	static final BlockPos POS = new BlockPos(0, 64, 0);
	FakeWorld world;
	FeederBlockEntity nursery;

	@BeforeAll
	static void load() {
		TestGame.load();
	}

	@BeforeEach
	void setUp() {
		world = new FakeWorld();
		nursery = world.put(new FeederBlockEntity(POS, ModBlocks.NURSERY.defaultBlockState()));
		nursery.setItem(0, new ItemStack(Items.WHEAT, 64));
	}

	void feed() {
		BreedingTroughTest.feed(world, nursery);
	}

	Cow calf() {
		return world.add(Mobs.baby(Cow.class, EntityTypes.COW, world.level));
	}

	static void fedTimes(Animal a, int n) {
		verify(a, times(n)).ageUp(anyInt(), eq(true));
	}

	@Test
	void aYoungAnimalEatsAndGrows() {
		Cow calf = calf();
		feed();
		fedTimes(calf, 1);
		verify(calf, never()).setInLove(org.mockito.ArgumentMatchers.any());
		assertEquals(63, nursery.getItem(0).getCount());
	}

	@Test
	void aLoneYoungAnimalNeedsNoPartner() {
		Cow calf = calf();
		feed();
		fedTimes(calf, 1);
	}

	@Test
	void grownAnimalsAreNotFed() {
		Cow cow = world.add(Mobs.adult(Cow.class, EntityTypes.COW, world.level));
		Cow other = world.add(Mobs.adult(Cow.class, EntityTypes.COW, world.level));
		feed();
		fedTimes(cow, 0);
		fedTimes(other, 0);
		verify(cow, never()).setInLove(org.mockito.ArgumentMatchers.any());
		assertEquals(64, nursery.getItem(0).getCount());
	}

	@Test
	void onlyItsOwnFood() {
		Pig piglet = world.add(Mobs.baby(Pig.class, EntityTypes.PIG, world.level));
		feed();
		fedTimes(piglet, 0);
	}

	@Test
	void eatsAtMostOnceEvery5Seconds() {
		Cow calf = calf();
		feed();
		world.time += 99;
		feed();
		fedTimes(calf, 1);
		world.time += 1; // 100 ticks after the first feed
		feed();
		fedTimes(calf, 2);
	}

	@Test
	void eatsUntilAboutHalfGrown() {
		Cow calf = Mobs.age(calf(), -12000);
		feed();
		fedTimes(calf, 1);
	}

	@Test
	void pastHalfGrownItIsKeptCloseButNotFed() {
		Cow calf = Mobs.age(calf(), -11999);
		feed();
		fedTimes(calf, 0);
		assertTrue(FeedGoal.isWanted(calf), "the nursery keeps calling it until it's grown");
	}

	@Test
	void aFramedNurseryFeedsOnlyTheAnimalsItsFramesAllow() {
		nursery.setItem(1, new ItemStack(Items.CARROT, 64));
		nursery.frames().set(Direction.NORTH, true);
		nursery.frames().setItem(Direction.NORTH, new ItemStack(Items.POTATO));
		Cow calf = calf();
		Pig piglet = world.add(Mobs.baby(Pig.class, EntityTypes.PIG, world.level));
		feed();
		fedTimes(calf, 0);
		fedTimes(piglet, 1);
		assertFalse(FeedGoal.isWanted(calf));
	}
}
