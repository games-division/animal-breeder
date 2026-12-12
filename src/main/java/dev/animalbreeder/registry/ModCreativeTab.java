// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.registry;

import dev.animalbreeder.AnimalBreeder;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** The "Animal Breeder" creative tab: Breeder, Nursery, Adult Gate, Baby Gate. */
public final class ModCreativeTab {
	private ModCreativeTab() {}

	public static final ResourceKey<CreativeModeTab> KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, AnimalBreeder.id("animal_breeder"));

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KEY, FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.animal_breeder"))
				.icon(() -> new ItemStack(ModBlocks.BREEDER_ITEM))
				.displayItems((params, output) -> {
					output.accept(ModBlocks.BREEDER_ITEM);
					output.accept(ModBlocks.NURSERY_ITEM);
					output.accept(ModBlocks.AQUATIC_BREEDER_ITEM);
					output.accept(ModBlocks.AQUATIC_NURSERY_ITEM);
					output.accept(ModBlocks.LURE_ITEM);
					for (net.minecraft.world.item.Item gate : new net.minecraft.world.item.Item[]{ModBlocks.ADULT_GATE_ITEM, ModBlocks.BABY_GATE_ITEM}) {
						for (String wood : ModComponents.WOODS) {
							ItemStack g = new ItemStack(gate);
							g.set(ModComponents.WOOD, wood);
							output.accept(g);
						}
					}
				})
				.build());
	}
}
