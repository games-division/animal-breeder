// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.animalbreeder.block.FlapGateBlock;
import dev.animalbreeder.block.GateBlock;
import dev.animalbreeder.block.GateBlockEntity;
import java.util.HashMap;
import java.util.Map;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws Animal Breeder gates in their own timber (owner, 2026-12-12: any wood; the block entity holds it), so the block
 * model is only a particle texture. The Adult Gate: a hinged farm gate (post, three rails, two uprights), swung 90
 * degrees towards its facing when open. The Baby Gate: two posts, a bar across their tops 1.5 blocks up, and a flap
 * hanging from the bar that lifts up and out towards its facing when open. Frames ride on the leaf / flap, hidden while
 * open.
 */
public final class GateRenderer implements BlockEntityRenderer<GateBlockEntity, GateRenderer.State> {
	private static final Map<String, RenderType> WOOD = new HashMap<>();

	private static RenderType wood(String w) {
		return WOOD.computeIfAbsent(w, k -> RenderTypes.entitySolid(Identifier.withDefaultNamespace("textures/block/" + k + "_planks.png")));
	}

	// Boxes in px, for facing south (gate along X, opening towards +Z); the adult's for a LEFT gate (post on the east).
	private static final float[][] ADULT_POST = {{14, 0, 6, 16, 16, 10}};
	private static final float[][] ADULT_CLOSED = {{0, 3, 7, 14, 5, 9}, {0, 8, 7, 14, 10, 9}, {0, 13, 7, 14, 15, 9}, {0, 3, 7, 2, 15, 9}, {7, 3, 7, 9, 15, 9}};
	private static final float[][] ADULT_OPEN = {{12, 3, 10, 14, 5, 24}, {12, 8, 10, 14, 10, 24}, {12, 13, 10, 14, 15, 24}, {12, 3, 22, 14, 15, 24}, {12, 3, 15, 14, 15, 17}};
	private static final float[][] FLAP_FRAME = {{0, 0, 6, 2, 24, 10}, {14, 0, 6, 16, 24, 10}, {2, 21, 6.5F, 14, 24, 9.5F}};
	private static final float[][] FLAP = {{2.5F, 2, 7.5F, 13.5F, 21, 8.5F}, {2.5F, 2, 7, 13.5F, 3.5F, 9}, {2.5F, 11, 7, 13.5F, 12.5F, 9}};
	private static final float FLAP_HINGE_Y = 21, FLAP_HINGE_Z = 8, FLAP_OPEN_DEG = -75;

	private final ItemModelResolver items;

	public GateRenderer(BlockEntityRendererProvider.Context ctx) {
		this.items = ctx.itemModelResolver();
	}

	public static final class State extends BlockEntityRenderState {
		final ItemStackRenderState[] items = {new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState(), new ItemStackRenderState()};
		final boolean[] framed = new boolean[4];
		boolean open, flap, right;
		Direction facing = Direction.SOUTH;
		String wood = "oak";
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GateBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		BlockState st = be.getBlockState();
		s.open = st.getValue(FenceGateBlock.OPEN);
		s.facing = st.getValue(FenceGateBlock.FACING);
		s.flap = st.getBlock() instanceof FlapGateBlock;
		s.right = st.getValue(GateBlock.HINGE) == DoorHingeSide.RIGHT;
		s.wood = be.wood();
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
	public boolean shouldRenderOffScreen() {
		return true; // an open leaf and the flap gate reach outside the block
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		int light = s.lightCoords;
		RenderType rt = wood(s.wood);
		pose.pushPose();
		// Turn the facing-south design to the gate's facing (as a blockstate y rotation would).
		pose.translate(0.5F, 0F, 0.5F);
		pose.rotateDegrees(Axis.YP, switch (s.facing) { case WEST -> -90F; case NORTH -> 180F; case EAST -> 90F; default -> 0F; });
		pose.translate(-0.5F, 0F, -0.5F);
		if (s.flap) {
			collector.submitCustomGeometry(pose, rt, (p, vc) -> boxes(p, vc, light, FLAP_FRAME, false));
			pose.pushPose();
			if (s.open) {
				pose.translate(0F, FLAP_HINGE_Y / 16F, FLAP_HINGE_Z / 16F);
				pose.rotateDegrees(Axis.XP, FLAP_OPEN_DEG);
				pose.translate(0F, -FLAP_HINGE_Y / 16F, -FLAP_HINGE_Z / 16F);
			}
			collector.submitCustomGeometry(pose, rt, (p, vc) -> boxes(p, vc, light, FLAP, false));
			pose.popPose();
		} else {
			collector.submitCustomGeometry(pose, rt, (p, vc) -> {
				boxes(p, vc, light, ADULT_POST, s.right);
				boxes(p, vc, light, s.open ? ADULT_OPEN : ADULT_CLOSED, s.right);
			});
		}
		pose.popPose();
		if (s.open) {
			return; // frames ride on the leaf / flap: hidden while it's swung away
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int i = d.get2DDataValue();
			if (s.framed[i]) {
				// Adult: on the leaf (1 px either side of the centre line). Flap: on the flap (0.5 px), a little higher.
				FrameRender.submit(pose, collector, light, d, (s.flap ? 0.5F : 1F) / 16F, s.flap ? 7F : 5F, s.items[i]);
			}
		}
	}

	/** Cuboids in px (x0, y0, z0, x1, y1, z1), mirrored across the block for a RIGHT gate; texture mapped by px. */
	private static void boxes(PoseStack.Pose p, VertexConsumer vc, int light, float[][] list, boolean mirror) {
		for (float[] b : list) {
			float x0 = mirror ? 16 - b[3] : b[0], x1 = mirror ? 16 - b[0] : b[3];
			cuboid(p, vc, light, x0, b[1], b[2], x1, b[4], b[5]);
		}
	}

	/** A face's UVs: its own width and height in px from the texture's corner, at most one texture across (as models do). */
	private static void cuboid(PoseStack.Pose p, VertexConsumer vc, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
		float X0 = x0 / 16, X1 = x1 / 16, Y0 = y0 / 16, Y1 = y1 / 16, Z0 = z0 / 16, Z1 = z1 / 16;
		float w = Math.min(x1 - x0, 16) / 16, h = Math.min(y1 - y0, 16) / 16, d = Math.min(z1 - z0, 16) / 16;
		quad(p, vc, light, 0, 0, -1, X1, Y0, Z0, X0, Y0, Z0, X0, Y1, Z0, X1, Y1, Z0, 0, h, w, 0); // north
		quad(p, vc, light, 0, 0, 1, X0, Y0, Z1, X1, Y0, Z1, X1, Y1, Z1, X0, Y1, Z1, 0, h, w, 0); // south
		quad(p, vc, light, -1, 0, 0, X0, Y0, Z0, X0, Y0, Z1, X0, Y1, Z1, X0, Y1, Z0, 0, h, d, 0); // west
		quad(p, vc, light, 1, 0, 0, X1, Y0, Z1, X1, Y0, Z0, X1, Y1, Z0, X1, Y1, Z1, 0, h, d, 0); // east
		quad(p, vc, light, 0, 1, 0, X0, Y1, Z1, X1, Y1, Z1, X1, Y1, Z0, X0, Y1, Z0, 0, d, w, 0); // up
		quad(p, vc, light, 0, -1, 0, X0, Y0, Z0, X1, Y0, Z0, X1, Y0, Z1, X0, Y0, Z1, 0, d, w, 0); // down
	}

	/** Four corners a..d counter-clockwise seen from outside; UV (u0,v0) at a's bottom-left, (u1,v1) top-right. */
	private static void quad(PoseStack.Pose p, VertexConsumer vc, int light, float nx, float ny, float nz,
			float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
			float u0, float v0, float u1, float v1) {
		vc.addVertex(p, ax, ay, az).setColor(0xFFFFFFFF).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, bx, by, bz).setColor(0xFFFFFFFF).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, cx, cy, cz).setColor(0xFFFFFFFF).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, dx, dy, dz).setColor(0xFFFFFFFF).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
	}
}
