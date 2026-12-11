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
 * A trough's frames (one per face, each with its own item) and its feed, drawn at render time.
 */
public final class FeederRenderer implements BlockEntityRenderer<FeederBlockEntity, FeederRenderer.State> {
	private final ItemModelResolver items;

	public FeederRenderer(BlockEntityRendererProvider.Context ctx) {
		this.items = ctx.itemModelResolver();
	}

	public static final class State extends BlockEntityRenderState {
		final ItemStackRenderState[] items = {new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState()};
		final boolean[] framed = new boolean[4];
		Direction.Axis axis = Direction.Axis.X;
		boolean neg, pos;
		int fill;
	}

	/** Feed surface heights (px) for fill 1..4: the floor is at 2, the walls' top at 9. */
	private static final float[] FEED_Y = {3.5F, 5F, 6.5F, 8F};
	private static final RenderType FEED = RenderTypes.entitySolid(dev.animalbreeder.AnimalBreeder.id("textures/block/feed.png"));

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FeederBlockEntity be, State s, float partialTick, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.axis = be.getBlockState().getValue(FeederBlock.AXIS);
		s.neg = be.getBlockState().getValue(FeederBlock.NEG);
		s.pos = be.getBlockState().getValue(FeederBlock.POS);
		s.fill = be.fill();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int i = d.get2DDataValue();
			s.framed[i] = be.hasFrame(d);
			ItemStack f = be.frameItem(d);
			if (f.isEmpty()) {
				s.items[i].clear();
			} else {
				items.updateForTopItem(s.items[i], f, ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong() + i);
			}
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (s.fill > 0) {
			submitFeed(s, pose, collector);
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int i = d.get2DDataValue();
			if (s.framed[i]) {
				FrameRender.submit(pose, collector, s.lightCoords, d, d.getAxis() != s.axis ? 5F / 16F : 7F / 16F, 1F, s.items[i]);
			}
		}
	}

	/** The feed: a flat surface filling the inside of the trough, higher the fuller it is (like a composter). */
	private static void submitFeed(State s, PoseStack pose, SubmitNodeCollector collector) {
		float y = FEED_Y[Math.min(4, s.fill) - 1] / 16F;
		float x0 = s.neg ? 0F : 3F / 16F, x1 = s.pos ? 1F : 13F / 16F; // up to the end walls, or through a join
		float z0 = 5F / 16F, z1 = 11F / 16F;
		int light = s.lightCoords;
		pose.pushPose();
		if (s.axis == Direction.Axis.Z) { // the trough runs along X here; turn it like the blockstate's y=90
			pose.translate(0.5F, 0F, 0.5F);
			pose.rotateDegrees(Axis.YP, -90F);
			pose.translate(-0.5F, 0F, -0.5F);
		}
		collector.submitCustomGeometry(pose, FEED, (p, vc) -> {
			vertex(p, vc, light, x0, y, z0, x0, z0);
			vertex(p, vc, light, x0, y, z1, x0, z1);
			vertex(p, vc, light, x1, y, z1, x1, z1);
			vertex(p, vc, light, x1, y, z0, x1, z0);
		});
		pose.popPose();
	}

	private static void vertex(PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer vc, int light, float x, float y, float z, float u, float v) {
		vc.addVertex(p, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0F, 1F, 0F);
	}
}
