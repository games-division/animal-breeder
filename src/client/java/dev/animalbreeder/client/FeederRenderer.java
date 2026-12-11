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
	private static final RenderType FRAME_WOOD = RenderTypes.entitySolid(net.minecraft.resources.Identifier.withDefaultNamespace("textures/block/birch_planks.png"));
	private static final RenderType FRAME_BACK = RenderTypes.entitySolid(net.minecraft.resources.Identifier.withDefaultNamespace("textures/block/item_frame.png"));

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
				submitFrame(s, d, s.items[i], pose, collector);
			}
		}
	}

	/**
	 * One frame, the same size on every face (8 x 8 px: a 1 px birch border round a 6 x 6 leather back), centred, 1..9 px
	 * up, standing 0.75 px off the wall; an end stops 1 px short of the block edge to make room for it.
	 */
	private static void submitFrame(State s, Direction face, ItemStackRenderState item, PoseStack pose, SubmitNodeCollector collector) {
		boolean longSide = face.getAxis() != s.axis;
		float back = longSide ? 5F / 16F : 7F / 16F; // the wall's outer face: long sides 5 px out, closed ends 7 px
		int light = s.lightCoords;
		pose.pushPose();
		pose.translate(0.5F, 0F, 0.5F);
		pose.rotateDegrees(Axis.YP, switch (face) { case EAST -> 90F; case NORTH -> 180F; case WEST -> -90F; default -> 0F; });
		// Now facing +Z; x across the face, y up.
		float b0 = back, bw = back + 0.75F / 16F, bp = back + 0.5F / 16F;
		collector.submitCustomGeometry(pose, FRAME_WOOD, (p, vc) -> {
			box(p, vc, light, -4, 1, -3, 9, b0, bw); // left post   (x -4..-3)
			box(p, vc, light, 3, 1, 4, 9, b0, bw);   // right post  (x 3..4)
			box(p, vc, light, -3, 1, 3, 2, b0, bw);  // bottom rail
			box(p, vc, light, -3, 8, 3, 9, b0, bw);  // top rail
		});
		collector.submitCustomGeometry(pose, FRAME_BACK, (p, vc) -> box(p, vc, light, -3, 2, 3, 8, b0, bp));
		if (!item.isEmpty()) {
			pose.translate(0F, 5F / 16F, bp + 0.005F);
			pose.scale(0.3F, 0.3F, 0.3F);
			item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
		}
		pose.popPose();
	}

	/** A box x0..x1, y0..y1 (px) across the face, z0..z1 (blocks) out from the centre; texture mapped by px. */
	private static void box(PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer vc, int light, float x0, float y0, float x1, float y1, float z0, float z1) {
		float X0 = x0 / 16F, X1 = x1 / 16F, Y0 = y0 / 16F, Y1 = y1 / 16F;
		float u0 = (x0 + 8) / 16F, u1 = (x1 + 8) / 16F, v0 = 1 - y1 / 16F, v1 = 1 - y0 / 16F;
		quad(p, vc, light, 0, 0, 1, X0, Y0, z1, X1, Y0, z1, X1, Y1, z1, X0, Y1, z1, u0, v1, u1, v0); // front
		quad(p, vc, light, 0, 1, 0, X0, Y1, z1, X1, Y1, z1, X1, Y1, z0, X0, Y1, z0, u0, v0, u1, v0 + (z1 - z0)); // top
		quad(p, vc, light, 0, -1, 0, X0, Y0, z0, X1, Y0, z0, X1, Y0, z1, X0, Y0, z1, u0, v1, u1, v1 + (z1 - z0)); // bottom
		quad(p, vc, light, -1, 0, 0, X0, Y0, z0, X0, Y0, z1, X0, Y1, z1, X0, Y1, z0, u0, v1, u0 + (z1 - z0), v0); // left
		quad(p, vc, light, 1, 0, 0, X1, Y0, z1, X1, Y0, z0, X1, Y1, z0, X1, Y1, z1, u1, v1, u1 + (z1 - z0), v0); // right
	}

	private static void quad(PoseStack.Pose p, com.mojang.blaze3d.vertex.VertexConsumer vc, int light, float nx, float ny, float nz,
			float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
			float u0, float v0, float u1, float v1) {
		vc.addVertex(p, ax, ay, az).setColor(0xFFFFFFFF).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, bx, by, bz).setColor(0xFFFFFFFF).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, cx, cy, cz).setColor(0xFFFFFFFF).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, dx, dy, dz).setColor(0xFFFFFFFF).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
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
