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
	public static BlockEntityType<dev.animalbreeder.block.GateBlockEntity> GATE;
	public static BlockEntityType<dev.animalbreeder.block.LureBlockEntity> LURE;

	public static void init() {
		FEEDER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, AnimalBreeder.id("feeder"),
				new BlockEntityType<>(FeederBlockEntity::new, Set.of(ModBlocks.BREEDER, ModBlocks.NURSERY, ModBlocks.AQUATIC_BREEDER, ModBlocks.AQUATIC_NURSERY)));
		GATE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, AnimalBreeder.id("gate"),
				new BlockEntityType<>(dev.animalbreeder.block.GateBlockEntity::new, Set.of(ModBlocks.ADULT_GATE, ModBlocks.BABY_GATE)));
		LURE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, AnimalBreeder.id("lure"),
				new BlockEntityType<>(dev.animalbreeder.block.LureBlockEntity::new, Set.of(ModBlocks.LURE)));
	}
}
