// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/** Breeder / Filtered Breeder / Nursery item. */
public class FeederItem extends BlockItem {
	public FeederItem(Block block, Properties props) {
		super(block, props);
	}

	/** Gates are named for their timber: "Spruce Adult Gate". */
	@Override
	public net.minecraft.network.chat.Component getName(net.minecraft.world.item.ItemStack stack) {
		String wood = stack.get(dev.animalbreeder.registry.ModComponents.WOOD);
		if (wood != null) {
			return net.minecraft.network.chat.Component.translatable("item.animal_breeder.in_wood",
					net.minecraft.network.chat.Component.translatable("wood.animal_breeder." + wood), super.getName(stack));
		}
		return super.getName(stack);
	}

}
