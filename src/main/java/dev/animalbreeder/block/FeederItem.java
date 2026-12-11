// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import dev.animalbreeder.AnimalKeys;
import dev.animalbreeder.registry.ModComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Breeder / Nursery item. A Breeder with an animal key is named for it ("Cow Breeder"); without one it's universal. */
public class FeederItem extends BlockItem {
	public FeederItem(Block block, Properties props) {
		super(block, props);
	}

	@Override
	public Component getName(ItemStack stack) {
		Item key = stack.get(ModComponents.BREEDER_KEY);
		if (key != null) {
			List<EntityType<?>> animals = AnimalKeys.animalsFor(key);
			if (!animals.isEmpty()) {
				return Component.translatable("block.animal_breeder.breeder.for", animals.get(0).getDescription());
			}
		}
		return super.getName(stack);
	}
}
