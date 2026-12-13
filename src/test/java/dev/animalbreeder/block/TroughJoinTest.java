// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.animalbreeder.TestGame;
import dev.animalbreeder.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** README "Troughs": joining two troughs end to end, and which faces take a frame. */
class TroughJoinTest {
	static final BlockPos POS = new BlockPos(0, 64, 0);
	static FeederBlock breeder, nursery;
	FakeWorld world;

	@BeforeAll
	static void load() {
		TestGame.load();
		breeder = (FeederBlock) ModBlocks.BREEDER;
		nursery = (FeederBlock) ModBlocks.NURSERY;
	}

	@BeforeEach
	void setUp() {
		world = new FakeWorld();
	}

	static BlockState lone(FeederBlock block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(FeederBlock.AXIS, axis);
	}

	/** Place a trough at {@code pos}, the player looking {@code looking}, clicking {@code face} of the block behind it. */
	BlockState place(FeederBlock block, BlockPos pos, Direction looking, Direction face, boolean sneaking) {
		BlockPlaceContext ctx = mock(BlockPlaceContext.class);
		when(ctx.getLevel()).thenReturn(world.level);
		when(ctx.getClickedPos()).thenReturn(pos);
		when(ctx.getHorizontalDirection()).thenReturn(looking);
		when(ctx.getClickedFace()).thenReturn(face);
		when(ctx.getClickLocation()).thenReturn(Vec3.atCenterOf(pos));
		when(ctx.isSecondaryUseActive()).thenReturn(sneaking);
		return block.getStateForPlacement(ctx);
	}

	@Test
	void aTroughShowsItsLongSideToThePlayer() {
		BlockState s = place(breeder, POS, Direction.NORTH, Direction.UP, false);
		assertEquals(Direction.Axis.X, s.getValue(FeederBlock.AXIS));
		assertFalse(FeederBlock.isJoined(s));
		s = place(breeder, POS, Direction.EAST, Direction.UP, false);
		assertEquals(Direction.Axis.Z, s.getValue(FeederBlock.AXIS));
	}

	@Test
	void placedAgainstTheEndOfALoneTroughItContinuesIt() {
		world.set(POS, lone(breeder, Direction.Axis.X));
		// Clicking the east end of the trough, looking east (which on its own would run the new trough along Z).
		BlockState s = place(breeder, POS.east(), Direction.EAST, Direction.EAST, false);
		assertEquals(Direction.Axis.X, s.getValue(FeederBlock.AXIS));
		assertTrue(s.getValue(FeederBlock.NEG), "joined on its west end");
		assertFalse(s.getValue(FeederBlock.POS));
		assertEquals(Direction.WEST, FeederBlock.partnerDir(s));
	}

	@Test
	void sneakingStopsAJoin() {
		world.set(POS, lone(breeder, Direction.Axis.X));
		BlockState s = place(breeder, POS.east(), Direction.NORTH, Direction.UP, true);
		assertFalse(FeederBlock.isJoined(s));
	}

	@Test
	void troughsJoinOnlyTheirOwnKind() {
		world.set(POS, lone(breeder, Direction.Axis.X));
		assertFalse(FeederBlock.isJoined(place(nursery, POS.east(), Direction.NORTH, Direction.UP, false)));
		assertTrue(FeederBlock.isJoined(place(breeder, POS.east(), Direction.NORTH, Direction.UP, false)));
	}

	@Test
	void troughsJoinEndToEndNotSideBySide() {
		world.set(POS, lone(breeder, Direction.Axis.X));
		BlockState s = place(breeder, POS.south(), Direction.NORTH, Direction.UP, false); // runs along X, beside it
		assertFalse(FeederBlock.isJoined(s));
	}

	@Test
	void aJoinedTroughTakesNoThird() {
		world.set(POS, lone(breeder, Direction.Axis.X).setValue(FeederBlock.NEG, true));
		world.set(POS.west(), lone(breeder, Direction.Axis.X).setValue(FeederBlock.POS, true));
		BlockState s = place(breeder, POS.east(), Direction.NORTH, Direction.UP, false);
		assertFalse(FeederBlock.isJoined(s));
	}

	@Test
	void aPairSplitsWhenOneHalfGoes() {
		BlockState joined = lone(breeder, Direction.Axis.X).setValue(FeederBlock.POS, true);
		BlockState after = breeder.updateShape(joined, world.level, null, POS, Direction.EAST, POS.east(), Blocks.AIR.defaultBlockState(), null);
		assertFalse(FeederBlock.isJoined(after));
	}

	@Test
	void aPairKeepsWhileBothHalvesPointAtEachOther() {
		BlockState west = lone(breeder, Direction.Axis.X).setValue(FeederBlock.POS, true);
		BlockState east = lone(breeder, Direction.Axis.X).setValue(FeederBlock.NEG, true);
		assertSame(west, breeder.updateShape(west, world.level, null, POS, Direction.EAST, POS.east(), east, null));
	}

	@Test
	void aLoneTroughJoinsANeighbourThatPointsAtIt() {
		BlockState lone = lone(breeder, Direction.Axis.X);
		BlockState east = lone(breeder, Direction.Axis.X).setValue(FeederBlock.NEG, true);
		BlockState after = breeder.updateShape(lone, world.level, null, POS, Direction.EAST, POS.east(), east, null);
		assertTrue(after.getValue(FeederBlock.POS));
		// ...but not one of another kind, nor one beside it.
		BlockState otherKind = lone(nursery, Direction.Axis.X).setValue(FeederBlock.NEG, true);
		assertFalse(FeederBlock.isJoined(breeder.updateShape(lone, world.level, null, POS, Direction.EAST, POS.east(), otherKind, null)));
		BlockState beside = lone(breeder, Direction.Axis.X).setValue(FeederBlock.NEG, true);
		assertFalse(FeederBlock.isJoined(breeder.updateShape(lone, world.level, null, POS, Direction.SOUTH, POS.south(), beside, null)));
	}

	@Test
	void theTwoHalvesOfAPairFindEachOther() {
		FeederBlockEntity west = world.put(new FeederBlockEntity(POS, lone(breeder, Direction.Axis.X).setValue(FeederBlock.POS, true)));
		FeederBlockEntity east = world.put(new FeederBlockEntity(POS.east(), lone(breeder, Direction.Axis.X).setValue(FeederBlock.NEG, true)));
		assertSame(east, west.partner());
		assertSame(west, east.partner());
		FeederBlockEntity alone = world.put(new FeederBlockEntity(POS.north(5), lone(breeder, Direction.Axis.X)));
		assertNull(alone.partner());
	}

	@Test
	void framesGoOnBothLongSidesAndUnjoinedEnds() {
		FeederBlockEntity be = new FeederBlockEntity(POS, lone(breeder, Direction.Axis.X));
		BlockState lone = lone(breeder, Direction.Axis.X);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			assertTrue(be.canFrame(lone, d), d.toString());
		}
		assertFalse(be.canFrame(lone, Direction.UP));
		assertFalse(be.canFrame(lone, Direction.DOWN));

		BlockState joinedEast = lone.setValue(FeederBlock.POS, true);
		assertTrue(be.canFrame(joinedEast, Direction.NORTH));
		assertTrue(be.canFrame(joinedEast, Direction.SOUTH));
		assertTrue(be.canFrame(joinedEast, Direction.WEST));
		assertFalse(be.canFrame(joinedEast, Direction.EAST), "the joined end takes no frame");

		BlockState alongZ = lone(breeder, Direction.Axis.Z).setValue(FeederBlock.NEG, true);
		assertFalse(be.canFrame(alongZ, Direction.NORTH));
		assertTrue(be.canFrame(alongZ, Direction.SOUTH));
		assertTrue(be.canFrame(alongZ, Direction.EAST));
	}

	@Test
	void aTroughHolds27Slots() {
		assertEquals(27, new FeederBlockEntity(POS, lone(breeder, Direction.Axis.X)).getContainerSize());
	}
}
