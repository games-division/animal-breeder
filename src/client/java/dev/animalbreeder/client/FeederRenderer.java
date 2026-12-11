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
 * The animal sign on a keyed Breeder: its key item, flat on the outside of both long sides, so a Cow Breeder shows
 * wheat and a Sheep Breeder wool. The Universal Breeder and the Nursery have none.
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
		if (be.key() == null) {
			s.item.clear();
		} else {
			items.updateForTopItem(s.item, new ItemStack(be.key()), ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong());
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
			// The south long side's outer face is 7/16 from the centre; sit just off it, halfway up the wall.
			pose.translate(0.0F, 5.5F / 16F, 7F / 16F + 0.01F);
			pose.scale(0.3F, 0.3F, 0.3F);
			s.item.submit(pose, collector, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
