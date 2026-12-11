// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.registry;

import dev.animalbreeder.AnimalBreeder;
import dev.animalbreeder.block.FeederBlockEntity;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	private ModBlockEntities() {}

	public static BlockEntityType<FeederBlockEntity> FEEDER;

	public static void init() {
		FEEDER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, AnimalBreeder.id("feeder"),
				new BlockEntityType<>(FeederBlockEntity::new, Set.of(ModBlocks.BREEDER, ModBlocks.FILTERED_BREEDER, ModBlocks.NURSERY)));
	}
}
