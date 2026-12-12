// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.client;

import dev.animalbreeder.registry.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

public class AnimalBreederClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockEntityRendererRegistry.register(ModBlockEntities.FEEDER, FeederRenderer::new);
		BlockEntityRendererRegistry.register(ModBlockEntities.GATE, GateRenderer::new);
		BlockEntityRendererRegistry.register(ModBlockEntities.LURE, LureRenderer::new);
	}
}
