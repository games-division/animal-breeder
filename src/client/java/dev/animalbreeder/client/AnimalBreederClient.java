// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.client;

import dev.animalbreeder.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class AnimalBreederClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ber(ModBlockEntities.FEEDER, FeederRenderer::new);
		ber(ModBlockEntities.GATE, GateRenderer::new);
	}

	/** 26.4: block entity renderers live in a client registry, keyed by the block entity type's id. */
	private static <T extends BlockEntity, S extends BlockEntityRenderState> void ber(BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider) {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
	}
}
