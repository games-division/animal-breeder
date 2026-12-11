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
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The item in a trough's frame, drawn flat in the frame on both long sides (the frame itself is in the block model).
 */
public final class FeederRenderer implements BlockEntityRenderer<FeederBlockEntity, FeederRenderer.State> {
	private final ItemModelResolver items;

	public FeederRenderer(BlockEntityRendererProvider.Context ctx) {
		this.items = ctx.itemModelResolver();
	}

	public static final class State extends BlockEntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		boolean alongZ, neg, pos;
		int fill;
	}

	/** Feed surface heights (px) for fill 1..4: the floor is at 2, the walls' top at 9. */
	private static final float[] FEED_Y = {3.5F, 5F, 6.5F, 8F};
	private static final RenderType FEED = RenderTypes.entitySolid(dev.animalbreeder.AnimalBreeder.id("textures/block/feed.png"));

	/** The feed: a flat surface filling the inside of the trough, higher the fuller it is (like a composter). */
	private static void submitFeed(State s, PoseStack pose, SubmitNodeCollector collector) {
		float y = FEED_Y[Math.min(4, s.fill) - 1] / 16F;
		float x0 = s.neg ? 0F : 2F / 16F, x1 = s.pos ? 1F : 14F / 16F; // up to the end walls, or through a join
		float z0 = 5F / 16F, z1 = 11F / 16F;
		int light = s.lightCoords;
		pose.pushPose();
		if (s.alongZ) { // the model's trough runs along X; turn it like the blockstate's y=90
			pose.translate(0.5F, 0F, 0.5F);
			pose.rotateDegrees(Axis.YP, -90F);
			pose.translate(-0.5F, 0F, -0.5F);
		}
		collector.submitCustomGeometry(pose, FEED, (p, vc) -> {
			vertex(p, vc, light, x0, y, z0, x0 * 16 / 16F, z0);
			vertex(p, vc, light, x0, y, z1, x0, z1);
			vertex(p, vc, light, x1, y, z1, x1, z1);
			vertex(p, vc, light, x1, y, z0, x1, z0);
		});
		pose.popPose();
	}

	private static void vertex(PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer vc, int light, float x, float y, float z, float u, float v) {
		vc.addVertex(p, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0F, 1F, 0F);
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
		s.neg = be.getBlockState().getValue(FeederBlock.NEG);
		s.pos = be.getBlockState().getValue(FeederBlock.POS);
		s.fill = be.fill();
		ItemStack f = be.filter();
		if (f.isEmpty() || !be.getBlockState().getValue(FeederBlock.FRAMED)) {
			s.item.clear();
		} else {
			items.updateForTopItem(s.item, f, ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong());
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (s.fill > 0) {
			submitFeed(s, pose, collector);
		}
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
			// The frame's back plate (on the south long side) faces out 5.5/16 from the centre, 2..8 px up.
			pose.translate(0.0F, 5F / 16F, 5.5F / 16F + 0.005F);
			pose.scale(0.3F, 0.3F, 0.3F);
			s.item.submit(pose, collector, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
