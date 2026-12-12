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

/** The Breeder and the Nursery (feeders / troughs), and the Adult and Baby Gates. */
public final class ModBlocks {
	private ModBlocks() {}

	public static final Block BREEDER = registerBlock("breeder", p -> new FeederBlock(p, FeederBlock.Kind.BREEDER));
	public static final Item BREEDER_ITEM = registerItem("breeder", BREEDER);

	public static final Block NURSERY = registerBlock("nursery", p -> new FeederBlock(p, FeederBlock.Kind.NURSERY));
	public static final Item NURSERY_ITEM = registerItem("nursery", NURSERY);

	public static final Block AQUATIC_BREEDER = registerBlock("aquatic_breeder", p -> new FeederBlock(p, FeederBlock.Kind.BREEDER, true), aquaticProps());
	public static final Item AQUATIC_BREEDER_ITEM = registerItem("aquatic_breeder", AQUATIC_BREEDER);

	public static final Block AQUATIC_NURSERY = registerBlock("aquatic_nursery", p -> new FeederBlock(p, FeederBlock.Kind.NURSERY, true), aquaticProps());
	public static final Item AQUATIC_NURSERY_ITEM = registerItem("aquatic_nursery", AQUATIC_NURSERY);

	public static final Block LURE = registerBlock("lure", dev.animalbreeder.block.LureBlock::new);
	public static final Item LURE_ITEM = registerItem("lure", LURE);

	public static final Block ADULT_GATE = registerBlock("adult_gate", p -> new dev.animalbreeder.block.GateBlock(p, dev.animalbreeder.block.GateBlock.Kind.ADULT));
	public static final Item ADULT_GATE_ITEM = registerItem("adult_gate", ADULT_GATE);

	public static final Block BABY_GATE = registerBlock("baby_gate", p -> new dev.animalbreeder.block.GateBlock(p, dev.animalbreeder.block.GateBlock.Kind.BABY));
	public static final Item BABY_GATE_ITEM = registerItem("baby_gate", BABY_GATE);

	private static BlockBehaviour.Properties props() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion();
	}

	/** Prismarine: stone-like, needs a pickaxe like prismarine. */
	private static BlockBehaviour.Properties aquaticProps() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(1.5f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion();
	}

	private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory) {
		return registerBlock(name, factory, props());
	}

	private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, AnimalBreeder.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
	}

	private static Item registerItem(String name, Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, AnimalBreeder.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new FeederItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
	}

	public static void init() {}
}
