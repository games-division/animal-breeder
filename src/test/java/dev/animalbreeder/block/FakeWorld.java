// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/** A few blocks, block entities and animals behind a stand-in server level: just what troughs and gates look at. */
final class FakeWorld {
	final ServerLevel level = mock(ServerLevel.class);
	final Map<BlockPos, BlockState> blocks = new HashMap<>();
	final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
	final List<Animal> animals = new ArrayList<>();
	long time = 1000;

	@SuppressWarnings("unchecked")
	FakeWorld() {
		when(level.getBlockState(any())).thenAnswer(i -> blocks.getOrDefault(((BlockPos) i.getArgument(0)).immutable(), Blocks.AIR.defaultBlockState()));
		when(level.getBlockEntity(any(BlockPos.class))).thenAnswer(i -> blockEntities.get(((BlockPos) i.getArgument(0)).immutable()));
		when(level.getFluidState(any())).thenReturn(Fluids.EMPTY.defaultFluidState());
		when(level.getGameTime()).thenAnswer(i -> time);
		when(level.getEntitiesOfClass(eq(Animal.class), any(AABB.class), any())).thenAnswer(i -> {
			AABB box = i.getArgument(1);
			Predicate<Animal> test = i.getArgument(2);
			return animals.stream().filter(a -> box.contains(a.getX(), a.getY(), a.getZ()) && test.test(a)).toList();
		});
	}

	void set(BlockPos pos, BlockState state) {
		blocks.put(pos, state);
	}

	<T extends BlockEntity> T put(T be) {
		blocks.put(be.getBlockPos(), be.getBlockState());
		blockEntities.put(be.getBlockPos(), be);
		be.setLevel(level);
		return be;
	}

	<T extends Animal> T add(T a) {
		animals.add(a);
		return a;
	}
}
