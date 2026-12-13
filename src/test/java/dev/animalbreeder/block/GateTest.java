// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.animalbreeder.Mobs;
import dev.animalbreeder.TestGame;
import dev.animalbreeder.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** README "Gates": one way, only the right animals, frames, pairs; and placing them. */
class GateTest {
	static final BlockPos POS = new BlockPos(0, 64, 0);
	static GateBlock adultGate;
	static FlapGateBlock babyGate;
	FakeWorld world;

	@BeforeAll
	static void load() {
		TestGame.load();
		adultGate = (GateBlock) ModBlocks.ADULT_GATE;
		babyGate = (FlapGateBlock) ModBlocks.BABY_GATE;
	}

	@BeforeEach
	void setUp() {
		world = new FakeWorld();
	}

	/** An adult gate at {@code pos} opening south (+Z), hung LEFT unless said. */
	GateBlockEntity adultGate(BlockPos pos, DoorHingeSide hinge) {
		BlockState s = adultGate.defaultBlockState().setValue(GateBlock.FACING, Direction.SOUTH).setValue(GateBlock.HINGE, hinge);
		return world.put(new GateBlockEntity(pos, s));
	}

	static void frame(GateBlockEntity gate, Direction face, Item item) {
		gate.frames().set(face, true);
		if (item != null) {
			gate.frames().setItem(face, new ItemStack(item));
		}
	}

	/** A grown animal {@code behind} blocks behind the gate's middle (negative: in front of it). */
	<T extends Animal> T adultAt(Class<T> cls, net.minecraft.world.entity.EntityType<?> type, double behind) {
		return Mobs.at(Mobs.adult(cls, type, world.level), 0.5, 64, 0.5 - behind);
	}

	Cow cowAt(double behind) {
		return adultAt(Cow.class, EntityTypes.COW, behind);
	}

	// ---- who passes ----------------------------------------------------------------------------------------

	@Test
	void theAdultGateLetsGrownAnimalsThrough() {
		adultGate(POS, DoorHingeSide.LEFT);
		assertTrue(adultGate.allows(world.level, POS, cowAt(1)));
	}

	@Test
	void theAdultGateBlocksYoungAnimals() {
		adultGate(POS, DoorHingeSide.LEFT);
		Cow calf = Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 0.5, 64, -0.5);
		assertFalse(adultGate.allows(world.level, POS, calf));
	}

	@Test
	void playersAndOtherEntitiesAreAlwaysBlocked() {
		adultGate(POS, DoorHingeSide.LEFT);
		assertFalse(adultGate.allows(world.level, POS, mock(Player.class)));
	}

	@Test
	void animalsCrossOnlyTheWayTheGateOpens() {
		adultGate(POS, DoorHingeSide.LEFT);
		assertTrue(adultGate.allows(world.level, POS, cowAt(3)), "from well behind");
		assertFalse(adultGate.allows(world.level, POS, cowAt(-1)), "from in front: the wrong way");
		assertFalse(adultGate.allows(world.level, POS, cowAt(-0.2)));
	}

	@Test
	void anAnimalThatHasStartedAcrossMayFinish() {
		adultGate(POS, DoorHingeSide.LEFT);
		Cow cow = cowAt(0.4);
		assertTrue(adultGate.allows(world.level, POS, cow));
		Mobs.at(cow, 0.5, 64, 0.9); // past the middle
		world.time += 20;
		assertTrue(adultGate.allows(world.level, POS, cow));
	}

	@Test
	void anAnimalInFrontCannotComeBackLater() {
		adultGate(POS, DoorHingeSide.LEFT);
		Cow cow = cowAt(0.4);
		assertTrue(adultGate.allows(world.level, POS, cow));
		Mobs.at(cow, 0.5, 64, 1.5);
		world.time += 200; // long since crossed
		assertFalse(adultGate.allows(world.level, POS, cow));
	}

	@Test
	void framesNarrowTheGateToCertainKinds() {
		GateBlockEntity gate = adultGate(POS, DoorHingeSide.LEFT);
		frame(gate, Direction.NORTH, Items.WHEAT); // the cow's key
		assertTrue(adultGate.allows(world.level, POS, cowAt(1)));
		assertFalse(adultGate.allows(world.level, POS, adultAt(Pig.class, EntityTypes.PIG, 1)));
	}

	@Test
	void eachFrameOnAGateIsItsOwnFilter() {
		GateBlockEntity gate = adultGate(POS, DoorHingeSide.LEFT);
		frame(gate, Direction.NORTH, Items.WHEAT);
		frame(gate, Direction.SOUTH, Items.CARROT); // pigs and rabbits
		assertTrue(adultGate.allows(world.level, POS, cowAt(1)));
		assertTrue(adultGate.allows(world.level, POS, adultAt(Pig.class, EntityTypes.PIG, 1)));
		assertFalse(adultGate.allows(world.level, POS, adultAt(Chicken.class, EntityTypes.CHICKEN, 1)));
	}

	@Test
	void anEmptyFrameLetsEveryAnimalOfItsAgeThrough() {
		GateBlockEntity gate = adultGate(POS, DoorHingeSide.LEFT);
		frame(gate, Direction.NORTH, null);
		assertTrue(adultGate.allows(world.level, POS, adultAt(Pig.class, EntityTypes.PIG, 1)));
	}

	@Test
	void pairedGatesShareTheirFrames() {
		adultGate(POS, DoorHingeSide.LEFT);
		GateBlockEntity right = adultGate(POS.west(), DoorHingeSide.RIGHT); // on the LEFT gate's right, looking south
		frame(right, Direction.SOUTH, Items.WHEAT);
		assertTrue(GateBlock.isPaired(world.level, POS, world.blocks.get(POS)));
		assertFalse(adultGate.allows(world.level, POS, adultAt(Pig.class, EntityTypes.PIG, 1)));
		assertTrue(adultGate.allows(world.level, POS, cowAt(1)));
	}

	@Test
	void gatesSideBySidePairOnlyWithOppositeHingesFacingTheSameWay() {
		BlockState left = adultGate(POS, DoorHingeSide.LEFT).getBlockState();
		assertEquals(POS.west(), GateBlock.partnerPos(POS, left));
		adultGate(POS.west(), DoorHingeSide.LEFT);
		assertFalse(GateBlock.isPaired(world.level, POS, left), "same hinge");
		world.set(POS.west(), adultGate.defaultBlockState().setValue(GateBlock.FACING, Direction.NORTH).setValue(GateBlock.HINGE, DoorHingeSide.RIGHT));
		assertFalse(GateBlock.isPaired(world.level, POS, left), "facing the other way");
		world.set(POS.west(), babyGate.defaultBlockState().setValue(GateBlock.FACING, Direction.SOUTH).setValue(GateBlock.HINGE, DoorHingeSide.RIGHT));
		assertFalse(GateBlock.isPaired(world.level, POS, left), "another kind of gate");
	}

	// ---- the Baby Gate -------------------------------------------------------------------------------------

	GateBlockEntity babyGate() {
		BlockState lower = babyGate.defaultBlockState().setValue(GateBlock.FACING, Direction.SOUTH);
		world.set(POS.above(), lower.setValue(FlapGateBlock.HALF, DoubleBlockHalf.UPPER));
		return world.put(new GateBlockEntity(POS, lower));
	}

	@Test
	void theBabyGateLetsOnlyYoungAnimalsThrough() {
		babyGate();
		Cow calf = Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 0.5, 64, -0.5);
		assertTrue(babyGate.allows(world.level, POS, calf));
		assertFalse(babyGate.allows(world.level, POS, cowAt(1)));
		assertFalse(babyGate.allows(world.level, POS, mock(Player.class)));
	}

	@Test
	void theBabyGateIsOneWayToo() {
		babyGate();
		Cow calf = Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 0.5, 64, 1.5);
		assertFalse(babyGate.allows(world.level, POS, calf));
	}

	@Test
	void theFlapsUpperHalfAnswersForTheGate() {
		GateBlockEntity gate = babyGate();
		frame(gate, Direction.NORTH, Items.POTATO);
		Pig piglet = Mobs.at(Mobs.baby(Pig.class, EntityTypes.PIG, world.level), 0.5, 65, -0.5);
		Cow calf = Mobs.at(Mobs.baby(Cow.class, EntityTypes.COW, world.level), 0.5, 65, -0.5);
		assertTrue(babyGate.allows(world.level, POS.above(), piglet));
		assertFalse(babyGate.allows(world.level, POS.above(), calf));
	}

	// ---- frames on gates -----------------------------------------------------------------------------------

	@Test
	void framesGoOnTheTwoFacesYouLookThrough() {
		BlockState s = adultGate.defaultBlockState().setValue(GateBlock.FACING, Direction.SOUTH).setValue(GateBlock.OPEN, false);
		assertTrue(GateBlock.canFrame(s, Direction.NORTH));
		assertTrue(GateBlock.canFrame(s, Direction.SOUTH));
		assertFalse(GateBlock.canFrame(s, Direction.EAST));
		assertFalse(GateBlock.canFrame(s, Direction.WEST));
		assertFalse(GateBlock.canFrame(s, Direction.UP));
	}

	@Test
	void onTheBabyGateFramesGoOnTheFlap() {
		BlockState lower = babyGate.defaultBlockState().setValue(GateBlock.FACING, Direction.EAST).setValue(GateBlock.OPEN, false);
		assertTrue(GateBlock.canFrame(lower, Direction.EAST));
		assertTrue(GateBlock.canFrame(lower, Direction.WEST));
		assertFalse(GateBlock.canFrame(lower.setValue(FlapGateBlock.HALF, DoubleBlockHalf.UPPER), Direction.EAST));
	}

	// ---- placing -------------------------------------------------------------------------------------------

	BlockState place(Direction looking, Vec3 click) {
		BlockPlaceContext ctx = mock(BlockPlaceContext.class);
		when(ctx.getLevel()).thenReturn(world.level);
		when(ctx.getClickedPos()).thenReturn(POS);
		when(ctx.getHorizontalDirection()).thenReturn(looking);
		when(ctx.getClickLocation()).thenReturn(click);
		return adultGate.getStateForPlacement(ctx);
	}

	@Test
	void aGateOpensTheWayThePlayerLooks() {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockState s = place(d, Vec3.atCenterOf(POS));
			assertEquals(d, s.getValue(GateBlock.FACING));
			assertFalse(s.getValue(GateBlock.OPEN));
		}
	}

	@Test
	void theClickedSideSetsThePost() {
		// Looking south, the player's right is west (-X).
		assertEquals(DoorHingeSide.RIGHT, place(Direction.SOUTH, new Vec3(0.2, 64.5, 0.5)).getValue(GateBlock.HINGE));
		assertEquals(DoorHingeSide.LEFT, place(Direction.SOUTH, new Vec3(0.8, 64.5, 0.5)).getValue(GateBlock.HINGE));
	}

	@Test
	void aSecondGateBesideTheFirstHangsFromTheOtherSide() {
		// A LEFT gate on our left (east, looking south): we take RIGHT, whichever side is clicked, and they pair.
		world.set(POS.east(), adultGate.defaultBlockState().setValue(GateBlock.FACING, Direction.SOUTH).setValue(GateBlock.HINGE, DoorHingeSide.LEFT));
		BlockState s = place(Direction.SOUTH, new Vec3(0.8, 64.5, 0.5));
		assertEquals(DoorHingeSide.RIGHT, s.getValue(GateBlock.HINGE));
		world.set(POS, s);
		assertTrue(GateBlock.isPaired(world.level, POS, s));
		assertTrue(GateBlock.isPaired(world.level, POS.east(), world.blocks.get(POS.east())));
	}

	@Test
	void aGateBesideOneFacingTheOtherWayDoesNotPair() {
		world.set(POS.east(), adultGate.defaultBlockState().setValue(GateBlock.FACING, Direction.NORTH).setValue(GateBlock.HINGE, DoorHingeSide.LEFT));
		assertEquals(DoorHingeSide.LEFT, place(Direction.SOUTH, new Vec3(0.8, 64.5, 0.5)).getValue(GateBlock.HINGE));
	}
}
