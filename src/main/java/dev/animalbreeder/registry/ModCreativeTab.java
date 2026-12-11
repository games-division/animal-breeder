// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.registry;

import dev.animalbreeder.AnimalBreeder;
import dev.animalbreeder.AnimalKeys;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The "Animal Breeder" creative tab: Universal Breeder, a Breeder for each animal, the Nursery. */
public final class ModCreativeTab {
	private ModCreativeTab() {}

	public static final ResourceKey<CreativeModeTab> KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, AnimalBreeder.id("animal_breeder"));

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KEY, FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.animal_breeder"))
				.icon(() -> new ItemStack(ModBlocks.BREEDER_ITEM))
				.displayItems((params, output) -> {
					output.accept(ModBlocks.BREEDER_ITEM);
					for (Item key : AnimalKeys.KEYS.keySet()) {
						ItemStack s = new ItemStack(ModBlocks.BREEDER_ITEM);
						s.set(ModComponents.BREEDER_KEY, key);
						output.accept(s);
					}
					output.accept(ModBlocks.NURSERY_ITEM);
				})
				.build());
	}
}
