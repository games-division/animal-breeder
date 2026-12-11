// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.animalbreeder.block.FeederBlock;
import dev.animalbreeder.block.FeederBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The item in a Filtered Breeder's frame, drawn flat in the frame on both long sides (the frame itself is in the block
 * model). Other troughs have no frame, so nothing is drawn.
 */
public final class FeederRenderer implements BlockEntityRenderer<FeederBlockEntity, FeederRenderer.State> {
	private final ItemModelResolver items;

	public FeederRenderer(BlockEntityRendererProvider.Context ctx) {
		this.items = ctx.itemModelResolver();
	}

	public static final class State extends BlockEntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		boolean alongZ;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FeederBlockEntity be, State s, float partialTick, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.alongZ = be.getBlockState().getValue(FeederBlock.AXIS) == Direction.Axis.Z;
		ItemStack f = be.filter();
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
		for (int side = 0; side < 2; side++) {
			pose.pushPose();
			pose.translate(0.5F, 0.0F, 0.5F);
			if (s.alongZ) {
				pose.rotateDegrees(Axis.YP, 90F);
			}
			if (side == 1) {
				pose.rotateDegrees(Axis.YP, 180F);
			}
			// The frame's back plate (on the south long side) faces out 7.5/16 from the centre, 2..8 px up.
			pose.translate(0.0F, 5F / 16F, 7.5F / 16F + 0.005F);
			pose.scale(0.3F, 0.3F, 0.3F);
			s.item.submit(pose, collector, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
