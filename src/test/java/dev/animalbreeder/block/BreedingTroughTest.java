// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import dev.animalbreeder.Mobs;
import dev.animalbreeder.TestGame;
import dev.animalbreeder.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** README "Breeding Trough rules", run against a trough's feeding with stand-in animals. */
class BreedingTroughTest {
	static final BlockPos POS = new BlockPos(0, 64, 0);
	FakeWorld world;
	FeederBlockEntity trough;

	@BeforeAll
	static void load() {
		TestGame.load();
	}

	@BeforeEach
	void setUp() {
		world = new FakeWorld();
		trough = world.put(new FeederBlockEntity(POS, ModBlocks.BREEDER.defaultBlockState()));
	}

	/** One feeding round (the trough feeds twice a second). */
	static void feed(FakeWorld world, FeederBlockEntity be) {
		for (int i = 0; i < 10; i++) {
			FeederBlockEntity.serverTick(world.level, be.getBlockPos(), be.getBlockState(), be);
		}
	}

	void feed() {
		feed(world, trough);
	}

	void fill(Item item, int count) {
		for (int i = 0; i < trough.getContainerSize(); i++) {
			if (trough.getItem(i).isEmpty()) {
				trough.setItem(i, new ItemStack(item, count));
				return;
			}
		}
	}

	/** {@code n} grown animals standing at the trough, ready to breed. */
	<T extends Animal> List<T> adults(int n, Class<T> cls, net.minecraft.world.entity.EntityType<?> type) {
		List<T> out = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			out.add(world.add(Mobs.at(Mobs.adult(cls, type, world.level), 0.5 + (i % 3) * 0.5, 64, 0.5)));
		}
		return out;
	}

	static void fed(Animal a) {
		verify(a, times(1)).setInLove(null);
	}

	static void notFed(Animal a) {
		verify(a, never()).setInLove(any());
	}

	@Test
	void twoReadyAnimalsOfAKindBothEat() {
		fill(Items.WHEAT, 64);
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		feed();
		cows.forEach(BreedingTroughTest::fed);
		assertEquals(62, trough.getItem(0).getCount());
	}

	@Test
	void aLoneAnimalIsNotFed() {
		fill(Items.WHEAT, 64);
		Cow cow = adults(1, Cow.class, EntityTypes.COW).get(0);
		feed();
		notFed(cow);
		assertEquals(64, trough.getItem(0).getCount());
	}

	@Test
	void anAnimalAlreadyInLoveCountsAsAPartner() {
		fill(Items.WHEAT, 64);
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		Mobs.inLove(cows.get(0));
		feed();
		notFed(cows.get(0)); // already in love: not fed again
		fed(cows.get(1));
	}

	@Test
	void partnersMustBeOfTheSameKind() {
		fill(Items.WHEAT, 64);
		Cow cow = adults(1, Cow.class, EntityTypes.COW).get(0);
		Sheep sheep = adults(1, Sheep.class, EntityTypes.SHEEP).get(0);
		feed();
		notFed(cow);
		notFed(sheep);
	}

	@Test
	void onlyAnimalsWithTheirFoodInTheTroughEat() {
		fill(Items.WHEAT, 64);
		List<Pig> pigs = adults(2, Pig.class, EntityTypes.PIG);
		feed();
		pigs.forEach(BreedingTroughTest::notFed);
	}

	@Test
	void anEmptyTroughFeedsNobody() {
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		feed();
		cows.forEach(BreedingTroughTest::notFed);
	}

	@Test
	void youngAndCoolingDownAnimalsAreNotFed() {
		fill(Items.WHEAT, 64);
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		Cow resting = Mobs.age(world.add(Mobs.adult(Cow.class, EntityTypes.COW, world.level)), 6000); // just bred
		Cow calf = world.add(Mobs.baby(Cow.class, EntityTypes.COW, world.level));
		feed();
		cows.forEach(BreedingTroughTest::fed);
		notFed(resting);
		notFed(calf);
	}

	@Test
	void restingAnimalsDoNotCountAsPartners() {
		fill(Items.WHEAT, 64);
		Cow cow = adults(1, Cow.class, EntityTypes.COW).get(0);
		Mobs.age(world.add(Mobs.adult(Cow.class, EntityTypes.COW, world.level)), 6000);
		world.add(Mobs.baby(Cow.class, EntityTypes.COW, world.level));
		feed();
		notFed(cow);
	}

	@Test
	void stopsAt16OfAKindCountingYoung() {
		fill(Items.WHEAT, 64);
		List<Cow> cows = adults(14, Cow.class, EntityTypes.COW);
		world.add(Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 6.5, 64, 0.5));
		world.add(Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), -5.5, 64, 0.5));
		feed();
		cows.forEach(BreedingTroughTest::notFed);
	}

	@Test
	void feedsBelowTheLimit() {
		fill(Items.WHEAT, 64);
		List<Cow> cows = adults(13, Cow.class, EntityTypes.COW);
		world.add(Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 6.5, 64, 0.5));
		world.add(Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), -5.5, 64, 0.5));
		feed();
		cows.forEach(BreedingTroughTest::fed);
	}

	@Test
	void theLimitCountsOnlyAnimalsWithin8Blocks() {
		fill(Items.WHEAT, 64);
		List<Cow> cows = adults(14, Cow.class, EntityTypes.COW);
		world.add(Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 10.5, 64, 0.5));
		world.add(Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 0.5, 64, -9.5));
		feed();
		cows.forEach(BreedingTroughTest::fed);
	}

	@Test
	void theLimitIsPerKind() {
		fill(Items.WHEAT, 64);
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		for (int i = 0; i < 16; i++) {
			world.add(Mobs.at(Mobs.baby(Sheep.class, EntityTypes.SHEEP, world.level), 5.5, 64, 0.5));
		}
		feed();
		cows.forEach(BreedingTroughTest::fed);
	}

	@Test
	void petsMustBeTamed() {
		fill(Items.BEEF, 64);
		List<Wolf> wild = adults(2, Wolf.class, EntityTypes.WOLF);
		wild.forEach(w -> doReturn(false).when(w).isTame());
		feed();
		wild.forEach(BreedingTroughTest::notFed);
	}

	@Test
	void tamedPetsEat() {
		fill(Items.BEEF, 64);
		List<Wolf> pets = adults(2, Wolf.class, EntityTypes.WOLF);
		feed();
		pets.forEach(BreedingTroughTest::fed);
	}

	@Test
	void aPetToldToSitIsLeftAlone() {
		fill(Items.BEEF, 64);
		List<Wolf> pets = adults(3, Wolf.class, EntityTypes.WOLF);
		doReturn(true).when(pets.get(0)).isOrderedToSit();
		feed();
		notFed(pets.get(0));
		fed(pets.get(1));
		fed(pets.get(2));
	}

	@Test
	void horsesMustBeTamed() {
		fill(Items.GOLDEN_CARROT, 64);
		List<Horse> horses = adults(2, Horse.class, EntityTypes.HORSE);
		horses.forEach(h -> doReturn(false).when(h).isTamed());
		feed();
		horses.forEach(BreedingTroughTest::notFed);
	}

	@Test
	void camelsNeedNoTaming() {
		fill(Items.CACTUS, 64);
		List<Camel> camels = adults(2, Camel.class, EntityTypes.CAMEL);
		camels.forEach(c -> doReturn(false).when(c).isTamed());
		feed();
		camels.forEach(BreedingTroughTest::fed);
	}

	@Test
	void axolotlBucketsComeBackAsWaterBuckets() {
		fill(Items.TROPICAL_FISH_BUCKET, 1); // buckets don't stack
		fill(Items.TROPICAL_FISH_BUCKET, 1);
		adults(2, Axolotl.class, EntityTypes.AXOLOTL).forEach(BreedingTroughTest::notFed);
		feed();
		int water = 0;
		for (int i = 0; i < trough.getContainerSize(); i++) {
			ItemStack s = trough.getItem(i);
			if (s.is(Items.TROPICAL_FISH_BUCKET)) {
				throw new AssertionError("a fish bucket is left");
			}
			water += s.is(Items.WATER_BUCKET) ? s.getCount() : 0;
		}
		assertEquals(2, water);
		world.animals.forEach(BreedingTroughTest::fed);
	}

	// ---- frames ------------------------------------------------------------------------------------------------

	@Test
	void aFramedTroughFeedsOnlyTheAnimalsItsFramesAllow() {
		fill(Items.WHEAT, 64);
		fill(Items.CARROT, 64);
		trough.frames().set(Direction.NORTH, true);
		trough.frames().setItem(Direction.NORTH, new ItemStack(Items.POTATO)); // the pig's key
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		List<Pig> pigs = adults(2, Pig.class, EntityTypes.PIG);
		feed();
		cows.forEach(BreedingTroughTest::notFed);
		pigs.forEach(BreedingTroughTest::fed);
	}

	@Test
	void anEmptyFrameFeedsEveryAnimal() {
		fill(Items.WHEAT, 64);
		trough.frames().set(Direction.NORTH, true);
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		feed();
		cows.forEach(BreedingTroughTest::fed);
	}

	// ---- joined troughs ----------------------------------------------------------------------------------------

	/** Joins a second trough on the east end of {@link #trough} and returns it. */
	FeederBlockEntity joinEast() {
		BlockState west = trough.getBlockState().setValue(FeederBlock.POS, true);
		BlockState east = ModBlocks.BREEDER.defaultBlockState().setValue(FeederBlock.NEG, true);
		world.blocks.put(POS, west);
		trough.setBlockState(west);
		return world.put(new FeederBlockEntity(POS.east(), east));
	}

	@Test
	void joinedTroughsShareTheirFood() {
		FeederBlockEntity other = joinEast();
		other.setItem(5, new ItemStack(Items.WHEAT, 10));
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		feed();
		feed(world, other); // the second half leaves the feeding to the first
		cows.forEach(BreedingTroughTest::fed);
		assertEquals(8, other.getItem(5).getCount());
	}

	@Test
	void joinedTroughsShareTheirFrames() {
		FeederBlockEntity other = joinEast();
		fill(Items.WHEAT, 64);
		fill(Items.CARROT, 64);
		other.frames().set(Direction.SOUTH, true);
		other.frames().setItem(Direction.SOUTH, new ItemStack(Items.POTATO));
		List<Cow> cows = adults(2, Cow.class, EntityTypes.COW);
		List<Pig> pigs = adults(2, Pig.class, EntityTypes.PIG);
		feed();
		cows.forEach(BreedingTroughTest::notFed);
		pigs.forEach(BreedingTroughTest::fed);
	}
}
