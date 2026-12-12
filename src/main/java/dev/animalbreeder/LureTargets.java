// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder;

import dev.animalbreeder.block.Frames;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a Lure's framed item calls (owner, 2026-12-12). Animals as frames choose them (their key item, or food they eat);
 * hostile mobs by what they drop, for mob farms and traps. An animal's key item always means the animal (slime balls are
 * the frog's, spider eyes the armadillo's).
 */
public final class LureTargets {
	private LureTargets() {}

	private static final Map<Item, List<EntityType<?>>> MONSTERS = new HashMap<>();

	static {
		MONSTERS.put(Items.GUNPOWDER, List.of(EntityTypes.CREEPER));
		MONSTERS.put(Items.ROTTEN_FLESH, List.of(EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.DROWNED, EntityTypes.ZOMBIE_VILLAGER));
		MONSTERS.put(Items.ARROW, List.of(EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.BOGGED));
		MONSTERS.put(Items.BONE, List.of(EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.BOGGED));
		MONSTERS.put(Items.STRING, List.of(EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER));
		MONSTERS.put(Items.ENDER_PEARL, List.of(EntityTypes.ENDERMAN));
		MONSTERS.put(Items.BLAZE_ROD, List.of(EntityTypes.BLAZE));
		MONSTERS.put(Items.MAGMA_CREAM, List.of(EntityTypes.MAGMA_CUBE));
		MONSTERS.put(Items.PHANTOM_MEMBRANE, List.of(EntityTypes.PHANTOM));
	}

	private static final Set<EntityType<?>> LURABLE = new java.util.HashSet<>();

	static {
		MONSTERS.values().forEach(LURABLE::addAll);
	}

	/** Can a Lure ever call this (non-animal) mob? Such mobs get the lure's walk goal. */
	public static boolean isLurable(Mob m) {
		return LURABLE.contains(m.getType());
	}

	/** Does this framed item call this mob? */
	public static boolean matches(Mob m, ItemStack item) {
		if (m instanceof Animal a) {
			return Frames.matches(a, item);
		}
		return !AnimalKeys.animalsFor(item).isEmpty() ? false : MONSTERS.getOrDefault(item.getItem(), List.of()).contains(m.getType());
	}
}
