package dev.evvie.waylandcraft.extras;

import org.joml.Vector4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/* Draws a flat application icon in the world, facing the camera. Used by the
 * second-person orbit mode, where windows are replaced by their inventory-style icons.
 */
public final class ExtrasIconRenderer {

	/* Building a render type per icon per frame allocates every frame; icons keep
	 * their texture for the whole session, so the type can be cached as well.
	 */
	private static final java.util.Map<Identifier, RenderType> TYPE_CACHE = new java.util.HashMap<>();

	private ExtrasIconRenderer() {}

	public static void renderIcon(LevelRenderContext ctx, Identifier texture, Vec3 center, float size, int tint) {
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vec3 forward = new Vec3(camera.forwardVector()).normalize();
		Vec3 up = new Vec3(camera.upVector()).normalize();
		Vec3 right = forward.cross(up);
		if(right.lengthSqr() < 1.0e-6) return;
		right = right.normalize();

		Vec3 topLeft = center.add(right.scale(-size / 2.0)).add(up.scale(size / 2.0));
		Vec3 spanX = right.scale(size);
		Vec3 spanY = up.scale(-size);

		Vec3 cameraPos = ctx.levelState().cameraRenderState.pos;
		PoseStack poseStack = ctx.poseStack();
		poseStack.pushPose();
		poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
		RenderType type = TYPE_CACHE.computeIfAbsent(texture, RenderTypes::entityCutout);
		ctx.submitNodeCollector().submitCustomGeometry(poseStack, type, new IconQuad(topLeft, spanX, spanY, tint));
		poseStack.popPose();
	}

	private record IconQuad(Vec3 origin, Vec3 spanX, Vec3 spanY, int tint) implements CustomGeometryRenderer {

		@Override
		public void render(Pose pose, VertexConsumer buffer) {
			Vec3 tl = origin;
			Vec3 tr = tl.add(spanX);
			Vec3 bl = tl.add(spanY);
			Vec3 br = bl.add(spanX);

			Vector4f p1 = pose.pose().transform(new Vector4f((float) tl.x, (float) tl.y, (float) tl.z, 1.0f));
			Vector4f p2 = pose.pose().transform(new Vector4f((float) bl.x, (float) bl.y, (float) bl.z, 1.0f));
			Vector4f p3 = pose.pose().transform(new Vector4f((float) br.x, (float) br.y, (float) br.z, 1.0f));
			Vector4f p4 = pose.pose().transform(new Vector4f((float) tr.x, (float) tr.y, (float) tr.z, 1.0f));

			int color = tint;
			float nx = 0.0f;
			float ny = 1.0f;
			float nz = 0.0f;

			buffer.addVertex(p1.x, p1.y, p1.z, color, 0.0f, 0.0f, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_SKY, nx, ny, nz);
			buffer.addVertex(p2.x, p2.y, p2.z, color, 0.0f, 1.0f, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_SKY, nx, ny, nz);
			buffer.addVertex(p3.x, p3.y, p3.z, color, 1.0f, 1.0f, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_SKY, nx, ny, nz);
			buffer.addVertex(p4.x, p4.y, p4.z, color, 1.0f, 0.0f, OverlayTexture.NO_OVERLAY, LightCoordsUtil.FULL_SKY, nx, ny, nz);
		}
	}
}
