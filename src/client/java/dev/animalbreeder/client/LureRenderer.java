// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.animalbreeder.block.LureBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Lure's item, lying on its tray. */
public final class LureRenderer implements BlockEntityRenderer<LureBlockEntity, LureRenderer.State> {
	private final ItemModelResolver items;

	public LureRenderer(BlockEntityRendererProvider.Context ctx) {
		this.items = ctx.itemModelResolver();
	}

	public static final class State extends BlockEntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(LureBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		ItemStack f = be.item();
		if (f.isEmpty()) {
			s.item.clear();
		} else {
			items.updateForTopItem(s.item, f, ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong());
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (s.item.isEmpty()) {
			return;
		}
		pose.pushPose();
		pose.translate(0.5F, 13.05F / 16F, 0.5F);
		pose.rotateDegrees(Axis.XP, -90F);
		pose.scale(0.5F, 0.5F, 0.5F);
		s.item.submit(pose, collector, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}
}
