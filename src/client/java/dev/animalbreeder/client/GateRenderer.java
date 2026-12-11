// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.animalbreeder.block.GateBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A gate's frames: on its two faces, centred on the gate, standing off its middle rails. */
public final class GateRenderer implements BlockEntityRenderer<GateBlockEntity, GateRenderer.State> {
	private final ItemModelResolver items;

	public GateRenderer(BlockEntityRendererProvider.Context ctx) {
		this.items = ctx.itemModelResolver();
	}

	public static final class State extends BlockEntityRenderState {
		final ItemStackRenderState[] items = {new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState()};
		final boolean[] framed = new boolean[4];
		boolean inWall;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GateBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.inWall = be.getBlockState().getValue(FenceGateBlock.IN_WALL);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int i = d.get2DDataValue();
			s.framed[i] = be.frames().has(d);
			ItemStack f = be.frames().item(d);
			if (f.isEmpty()) {
				s.items[i].clear();
			} else {
				items.updateForTopItem(s.items[i], f, ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong() + i);
			}
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int i = d.get2DDataValue();
			if (s.framed[i]) {
				// The gate's rails are 1 px either side of its centre line; a gate in a wall sits 3 px lower.
				FrameRender.submit(pose, collector, s.lightCoords, d, 1F / 16F, s.inWall ? 4F : 7F, s.items[i]);
			}
		}
	}
}
