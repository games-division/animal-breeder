// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.registry;

import dev.animalbreeder.AnimalBreeder;
import dev.animalbreeder.block.FeederBlock;
import dev.animalbreeder.block.FeederItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The Breeder, Filtered Breeder and Nursery: feeders (troughs) that share one block entity. */
public final class ModBlocks {
	private ModBlocks() {}

	public static final Block BREEDER = registerBlock("breeder", p -> new FeederBlock(p, FeederBlock.Kind.BREEDER));
	public static final Item BREEDER_ITEM = registerItem("breeder", BREEDER);

	public static final Block FILTERED_BREEDER = registerBlock("filtered_breeder", p -> new FeederBlock(p, FeederBlock.Kind.FILTERED));
	public static final Item FILTERED_BREEDER_ITEM = registerItem("filtered_breeder", FILTERED_BREEDER);

	public static final Block NURSERY = registerBlock("nursery", p -> new FeederBlock(p, FeederBlock.Kind.NURSERY));
	public static final Item NURSERY_ITEM = registerItem("nursery", NURSERY);

	private static BlockBehaviour.Properties props() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion();
	}

	private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, AnimalBreeder.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props().setId(key)));
	}

	private static Item registerItem(String name, Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, AnimalBreeder.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new FeederItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
	}

	public static void init() {}
}
