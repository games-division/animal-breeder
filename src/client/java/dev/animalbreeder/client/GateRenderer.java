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

/** A gate half's frames: on its two faces, on the leaf (hidden while the gate is open). */
public final class GateRenderer implements BlockEntityRenderer<GateBlockEntity, GateRenderer.State> {
	private final ItemModelResolver items;

	public GateRenderer(BlockEntityRendererProvider.Context ctx) {
		this.items = ctx.itemModelResolver();
	}

	public static final class State extends BlockEntityRenderState {
		final ItemStackRenderState[] items = {new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState()};
		final boolean[] framed = new boolean[4];
		boolean open;
		boolean left;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GateBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.open = be.getBlockState().getValue(FenceGateBlock.OPEN);
		s.left = be.getBlockState().getValue(dev.animalbreeder.block.GateBlock.HINGE) == net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT;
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
		if (s.open) {
			return; // the frames swing away with the leaves: hidden while the gate is open
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int i = d.get2DDataValue();
			if (s.framed[i]) {
				// On the leaf, between its middle stile and the post, standing off the 1 px-from-centre leaf face.
				FrameRender.submit(pose, collector, s.lightCoords, d, 1F / 16F, 5F, s.items[i]);
			}
		}
	}
}
