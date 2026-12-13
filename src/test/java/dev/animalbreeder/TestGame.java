// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;

/**
 * Loads the game for unit tests: the mod's blocks (registered before the vanilla registries freeze, as Fabric does),
 * vanilla's item tags (wool, animal foods) and item components (so item stacks can be made).
 */
public final class TestGame {
	private static boolean loaded;

	private TestGame() {}

	public static synchronized void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		new AnimalBreeder().onInitialize(); // Fabric keeps the registries open for mods, as in the game
		BuiltInRegistries.REGISTRY.forEach(Registry::freeze);
		try (MultiPackResourceManager rm = new MultiPackResourceManager(PackType.SERVER_DATA, List.<net.minecraft.server.packs.PackResources>of(ServerPacksSource.createVanillaPackSource().fullResources()))) {
			TagLoader.loadTagsForExistingRegistries(rm, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
					.forEach(Registry.PendingTags::apply);
		}
		BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
				.forEach(DataComponentInitializers.PendingComponents::apply);
	}
}
