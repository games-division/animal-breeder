// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.animalbreeder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

/**
 * One fitted frame, the same size everywhere (8 x 8 px: a 1 px birch border round a 6 x 6 leather back), standing
 * 0.75 px off a face, with its item flat in it. Used by troughs and gates.
 */
final class FrameRender {
	private FrameRender() {}

	private static final RenderType WOOD = RenderTypes.entitySolid(Identifier.withDefaultNamespace("textures/block/birch_planks.png"));
	private static final RenderType BACK = RenderTypes.entitySolid(Identifier.withDefaultNamespace("textures/block/item_frame.png"));

	/**
	 * @param back distance (blocks) from the block's centre to the face the frame stands on
	 * @param bottom the frame's lowest pixel row (it is 8 px tall)
	 */
	static void submit(PoseStack pose, SubmitNodeCollector collector, int light, Direction face, float back, float bottom, ItemStackRenderState item) {
		pose.pushPose();
		pose.translate(0.5F, 0F, 0.5F);
		pose.rotateDegrees(Axis.YP, switch (face) { case EAST -> 90F; case NORTH -> 180F; case WEST -> -90F; default -> 0F; });
		// Now facing +Z; x across the face, y up.
		float b0 = back, bw = back + 0.75F / 16F, bp = back + 0.5F / 16F, y = bottom;
		collector.submitCustomGeometry(pose, WOOD, (p, vc) -> {
			box(p, vc, light, -4, y, -3, y + 8, b0, bw); // left post
			box(p, vc, light, 3, y, 4, y + 8, b0, bw);   // right post
			box(p, vc, light, -3, y, 3, y + 1, b0, bw);  // bottom rail
			box(p, vc, light, -3, y + 7, 3, y + 8, b0, bw); // top rail
		});
		collector.submitCustomGeometry(pose, BACK, (p, vc) -> box(p, vc, light, -3, y + 1, 3, y + 7, b0, bp));
		if (!item.isEmpty()) {
			pose.translate(0F, (y + 4) / 16F, bp + 0.005F);
			pose.scale(0.3F, 0.3F, 0.3F);
			item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
		}
		pose.popPose();
	}

	/** A box x0..x1, y0..y1 (px) across the face, z0..z1 (blocks) out from the centre; texture mapped by px. */
	private static void box(PoseStack.Pose p, VertexConsumer vc, int light, float x0, float y0, float x1, float y1, float z0, float z1) {
		float X0 = x0 / 16F, X1 = x1 / 16F, Y0 = y0 / 16F, Y1 = y1 / 16F;
		float u0 = (x0 + 8) / 16F, u1 = (x1 + 8) / 16F, v0 = 1 - y1 / 16F, v1 = 1 - y0 / 16F;
		quad(p, vc, light, 0, 0, 1, X0, Y0, z1, X1, Y0, z1, X1, Y1, z1, X0, Y1, z1, u0, v1, u1, v0); // front
		quad(p, vc, light, 0, 1, 0, X0, Y1, z1, X1, Y1, z1, X1, Y1, z0, X0, Y1, z0, u0, v0, u1, v0 + (z1 - z0)); // top
		quad(p, vc, light, 0, -1, 0, X0, Y0, z0, X1, Y0, z0, X1, Y0, z1, X0, Y0, z1, u0, v1, u1, v1 + (z1 - z0)); // bottom
		quad(p, vc, light, -1, 0, 0, X0, Y0, z0, X0, Y0, z1, X0, Y1, z1, X0, Y1, z0, u0, v1, u0 + (z1 - z0), v0); // left
		quad(p, vc, light, 1, 0, 0, X1, Y0, z1, X1, Y0, z0, X1, Y1, z0, X1, Y1, z1, u1, v1, u1 + (z1 - z0), v0); // right
	}

	private static void quad(PoseStack.Pose p, VertexConsumer vc, int light, float nx, float ny, float nz,
			float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
			float u0, float v0, float u1, float v1) {
		vc.addVertex(p, ax, ay, az).setColor(0xFFFFFFFF).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, bx, by, bz).setColor(0xFFFFFFFF).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, cx, cy, cz).setColor(0xFFFFFFFF).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
		vc.addVertex(p, dx, dy, dz).setColor(0xFFFFFFFF).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
	}
}
