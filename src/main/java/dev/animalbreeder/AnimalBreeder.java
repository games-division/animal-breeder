// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder;

import dev.animalbreeder.registry.ModBlockEntities;
import dev.animalbreeder.registry.ModBlocks;
import dev.animalbreeder.registry.ModComponents;
import dev.animalbreeder.registry.ModCreativeTab;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AnimalBreeder implements ModInitializer {
	public static final String MOD_ID = "animal_breeder";
	public static final Logger LOGGER = LoggerFactory.getLogger("Animal Breeder");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModBlocks.init();
		ModBlockEntities.init();
		ModCreativeTab.init();
		// Sneak + right-click a trough or gate with an item frame fits one of our frames (vanilla would skip the block and hang
		// an item frame entity on it).
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
			if (player.isSpectator() || !player.isSecondaryUseActive() || !stack.is(net.minecraft.world.item.Items.ITEM_FRAME)
					|| !(level.getBlockEntity(hit.getBlockPos()) instanceof dev.animalbreeder.block.Frames.Holder)) {
				return net.minecraft.world.InteractionResult.PASS;
			}
			return dev.animalbreeder.block.Frames.fit(level, hit.getBlockPos(), player, stack, hit.getDirection());
		});
		// Hitting a frame on a trough, gate or lure knocks the frame, not the block (owner, 2026-12-12).
		net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (player.isSpectator()) {
				return net.minecraft.world.InteractionResult.PASS;
			}
			net.minecraft.world.InteractionResult r = dev.animalbreeder.block.Frames.hit(level, pos, player, direction);
			return r != null ? r : net.minecraft.world.InteractionResult.PASS;
		});
		// Goal-driven animals get the "walk to the trough" goal (each once: the weak set remembers who has it).
		java.util.Set<net.minecraft.world.entity.Entity> withGoal = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof net.minecraft.world.entity.animal.Animal a && withGoal.add(a)) {
				((dev.animalbreeder.mixin.MobAccessor) a).animalBreeder$goals().addGoal(a instanceof net.minecraft.world.entity.TamableAnimal ? dev.animalbreeder.ai.FeedGoal.PET_PRIORITY : dev.animalbreeder.ai.FeedGoal.PRIORITY,
						new dev.animalbreeder.ai.FeedGoal(a));
			} else if (entity instanceof net.minecraft.world.entity.monster.Monster m && dev.animalbreeder.LureTargets.isLurable(m) && withGoal.add(m)) {
				((dev.animalbreeder.mixin.MobAccessor) m).animalBreeder$goals().addGoal(dev.animalbreeder.ai.FeedGoal.MONSTER_PRIORITY, new dev.animalbreeder.ai.FeedGoal(m));
			}
		});
		LOGGER.info("Animal Breeder loaded");
	}
}
