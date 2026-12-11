// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder;

import dev.animalbreeder.registry.ModBlockEntities;
import dev.animalbreeder.registry.ModBlocks;
import dev.animalbreeder.registry.ModComponents;
import dev.animalbreeder.registry.ModCreativeTab;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AnimalBreeder implements ModInitializer {
	public static final String MOD_ID = "animal_breeder";
	public static final Logger LOGGER = LoggerFactory.getLogger("Animal Breeder");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModBlocks.init();
		ModBlockEntities.init();
		ModCreativeTab.init();
		LOGGER.info("Animal Breeder loaded");
	}
}
