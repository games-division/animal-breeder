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

	public static void init() {}
}
