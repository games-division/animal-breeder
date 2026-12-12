// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.registry;

import dev.animalbreeder.AnimalBreeder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;

public final class ModComponents {
	private ModComponents() {}

	/** Retired (0.1.x per-animal Breeders, replaced by the Filtered Breeder in 0.2.0). Still registered so old items load. */
	public static final DataComponentType<Item> BREEDER_KEY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			AnimalBreeder.id("breeder_key"), DataComponentType.<Item>builder()
					.persistent(BuiltInRegistries.ITEM.byNameCodec())
					.networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)).build());

	/** A gate's timber (owner, 2026-12-12: gates in any wood): oak, spruce, birch... Taken from the fence gate it's made from. */
	public static final DataComponentType<String> WOOD = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			AnimalBreeder.id("wood"), DataComponentType.<String>builder()
					.persistent(com.mojang.serialization.Codec.STRING)
					.networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	/** The timbers a gate can be made of (vanilla fence gates); textures are {@code textures/block/<wood>_planks.png}. */
	public static final java.util.List<String> WOODS = java.util.List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
			"mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped");

	public static void init() {}
}
