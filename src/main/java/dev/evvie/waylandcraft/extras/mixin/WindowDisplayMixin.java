package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.bridge.WLCAbstractWindow;
import dev.evvie.waylandcraft.bridge.WLCSurface;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.grabs.MoveGrab;
import dev.evvie.waylandcraft.math.WorldPlane;
import dev.evvie.waylandcraft.render.RenderUtils;
import dev.evvie.waylandcraft.render.WindowFramebuffer;
import dev.evvie.waylandcraft.settings.WaylandCraftSettings;
import dev.evvie.waylandcraft.utils.WaylandCraftUtils;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import dev.evvie.waylandcraft.displays.WindowDisplay.DisplayHitResult;
import dev.evvie.waylandcraft.displays.WindowDisplay;
import dev.evvie.waylandcraft.displays.AbstractWindowDisplay;

import dev.evvie.waylandcraft.displays.AbstractWindowDisplay.AttachState;

@Mixin(WindowDisplay.class)
public abstract class WindowDisplayMixin extends AbstractWindowDisplay {
	@Shadow
	native public boolean isValid();

	@Shadow
	native public DisplayHitResult intersect(Vec3 pos, Vec3 dir);

	@Unique
	private WindowDisplay extrasSelf() {
		return (WindowDisplay)(Object)this;
	}

	@Final @Shadow
	public WLCAbstractWindow window;

	@Shadow
	public double anchorDistance;

	@Unique
	/* Per-window zoom (physical size multiplier) */
	public float zoom = 1.0f;

	@Unique
	/* Size set by dragging an edge in the third-person editor. Applied only in
	 * third person views, so the first person size stays untouched.
	 */
	public float thirdScale = 1.0f;

	@Unique
	/* True while the user is dragging extrasSelf() window in the third-person editor */
	public boolean manualDragging = false;

	@Unique
	/* Extra size multiplier applied while following in non-first-person views */
	public float followScale = 1.0f;

	@Unique
	/* Follow mode state */
	public boolean following = false;

	@Unique
	public double followDistance = 1.8;

	@Unique
	public Vec3 followVelocity = Vec3.ZERO;

	@Unique
	/* Fixed world-space direction from the player to the follow anchor.
	 * Computed when follow mode is enabled and kept fixed afterwards, so turning the
	 * camera around does not move the window — you can always look at it.
	 */
	public Vec3 followAnchorDir = new Vec3(1, 0, 0);

	@Unique
	/* Slot inside the follow grid (used in the third person views) */
	public int followSlot = 0;

	@Unique
	/* Offset from the player where the window was when follow mode was enabled.
	 * Used in first person: the window stays at its own spot and follows the player.
	 */
	public @Nullable Vec3 followOffsetWorld = null;

	@Unique
	/* Manual placement from the third-person drag mode (M).
	 * Body-frame offset from the player's feet: x = right, y = up, z = forward.
	 * When set, follow mode in third person uses extrasSelf() spot instead of the grid.
	 */
	public @Nullable Vec3 followManualOffset = null;

	@Unique
	/* Billboard rotation is paused while the player is pointing at the window,
	 * so that corners stay in place for a moment.
	 */
	private long orientationHoldUntil = 0L;

	@Unique
	/* Smoothed yaw/pitch of the billboard orientation (radians).
	 * Only these two angles are interpolated, so the window can never get a roll
	 * and its corners never look skewed while it turns.
	 */
	private double smoothedYaw = Double.NaN;

	@Unique
	private double smoothedPitch = Double.NaN;

	@Unique
	private boolean applyingSmoothedOrientation = false;

	@Unique
	/* Eased resuming of the billboard animation after the hover pause */
	private boolean wasOrientationHeld = false;

	@Unique
	private long lastResumeMillis = 0L;

	@Unique
	private static final double BILLBOARD_TAU = 0.18;

	@Unique
	private static final double FOLLOW_STIFFNESS = 70.0;

	@Unique
	private static final double FOLLOW_DAMPING = 14.0;

	@Unique
	private static final double FOLLOW_BASE_HEIGHT = 1.25;

	@Unique
	private static final double FOLLOW_FORWARD_FACTOR = 0.5;

	@Unique
	private static final double FOLLOW_UP_OFFSET = 0.15;

	@Overwrite
	public void updateGeometry() {
		boolean firstPerson = Minecraft.getInstance().options.getCameraType().isFirstPerson();
		float base = zoom / WaylandCraft.instance.settings.getPixelsPerBlock();
		if(!firstPerson) base *= thirdScale;
		setPixelScale(base * followScale);
		width = window.geometry.width();
		height = window.geometry.height();
		geometryX = window.geometry.x();
		geometryY = window.geometry.y();
	}

	@Unique
	private static final double OUTLINE_CORNER_RADIUS_PX = 10.0;

	@Unique
	/* Render a thin outline along the window quad edges, with rounded corners */
	public void renderOutline(LevelRenderContext ctx, int color, float width) {
		if(!isValid()) return;
		updateGeometry();
		
		Vec3 cameraPos = ctx.levelState().cameraRenderState.pos;
		Vec3 offset = normal().scale(0.01);
		Vec3 origin = origin().add(offset);
		Vec3 lx = localX();
		Vec3 ly = localY();
		
		int w = pixelWidth();
		int h = pixelHeight();
		double radius = Math.min(OUTLINE_CORNER_RADIUS_PX, Math.min(w, h) / 2.0);
		
		// Rounded rectangle perimeter: straight edges plus quarter-circle corners
		java.util.ArrayList<Vec3> points = new java.util.ArrayList<>();
		final int arcSegments = 6;
		
		// top edge (left -> right)
		addPoint(points, origin, lx, ly, radius, 0);
		addPoint(points, origin, lx, ly, w - radius, 0);
		// top-right corner
		for(int i = 1; i <= arcSegments; i++) {
			double angle = (Math.PI / 2.0) * i / arcSegments;
			double px = w - radius + Math.sin(angle) * radius;
			double py = radius - Math.cos(angle) * radius;
			addPoint(points, origin, lx, ly, px, py);
		}
		// right edge
		addPoint(points, origin, lx, ly, w, h - radius);
		// bottom-right corner
		for(int i = 1; i <= arcSegments; i++) {
			double angle = (Math.PI / 2.0) * i / arcSegments;
			double px = w - radius + Math.cos(angle) * radius;
			double py = h - radius + Math.sin(angle) * radius;
			addPoint(points, origin, lx, ly, px, py);
		}
		// bottom edge
		addPoint(points, origin, lx, ly, radius, h);
		// bottom-left corner
		for(int i = 1; i <= arcSegments; i++) {
			double angle = (Math.PI / 2.0) * i / arcSegments;
			double px = radius - Math.sin(angle) * radius;
			double py = h - radius + Math.cos(angle) * radius;
			addPoint(points, origin, lx, ly, px, py);
		}
		// left edge
		addPoint(points, origin, lx, ly, 0, radius);
		// top-left corner
		for(int i = 1; i <= arcSegments; i++) {
			double angle = (Math.PI / 2.0) * i / arcSegments;
			double px = radius - Math.cos(angle) * radius;
			double py = radius - Math.sin(angle) * radius;
			addPoint(points, origin, lx, ly, px, py);
		}
		// close the loop
		addPoint(points, origin, lx, ly, radius, 0);
		
		PoseStack poseStack = ctx.poseStack();
		poseStack.pushPose();
		poseStack.translate(cameraPos.scale(-1));
		RenderUtils.renderLineStrip(poseStack, ctx.submitNodeCollector(), points.toArray(new Vec3[0]), color, width);
		poseStack.popPose();
	}

	@Unique
	private static void addPoint(java.util.List<Vec3> points, Vec3 origin, Vec3 lx, Vec3 ly, double px, double py) {
		points.add(origin.add(lx.scale(px)).add(ly.scale(py)));
	}

	@Unique
	/* Pause billboard rotation for the given amount of milliseconds */
	public void holdOrientation(long millis) {
		orientationHoldUntil = Math.max(orientationHoldUntil, System.currentTimeMillis() + millis);
	}

	@Unique
	/* Whether billboard rotation is currently allowed to run */
	public boolean orientationAllowed() {
		long now = System.currentTimeMillis();
		boolean allowed = now >= orientationHoldUntil;
		
		if(allowed && wasOrientationHeld) {
			lastResumeMillis = now;
			wasOrientationHeld = false;
		}
		else if(!allowed) {
			wasOrientationHeld = true;
		}
		
		return allowed;
	}

	@Unique
	public void resizeThirdPersonBy(double factor) {
		thirdScale = (float) Math.clamp(thirdScale * factor, 0.15d, 4.0d);
	}

	@Unique
	/* Scale the physical size of the window. Positive steps zoom in */
	public void zoomBy(double steps) {
		double factor = Math.pow(1.1d, steps);
		zoom = (float) Math.clamp(zoom * factor, 0.15d, 4.0d);
	}

	@Unique
	/* Rotate the window by extra yaw (around world Y) and pitch (around its right axis).
	 * Used when the player rotates a carried window with the left mouse button.
	 */
	public void applyRotationOffsets(double yawDeg, double pitchDeg) {
		if(Math.abs(yawDeg) < 1.0e-6 && Math.abs(pitchDeg) < 1.0e-6) return;
		
		Vec3 n = normal;
		Vec3 d = down;
		
		double yaw = Math.toRadians(yawDeg);
		double pitch = Math.toRadians(pitchDeg);
		
		n = rotateAroundAxis(n, new Vec3(0, 1, 0), yaw);
		d = rotateAroundAxis(d, new Vec3(0, 1, 0), yaw);
		
		Vec3 right = n.cross(d);
		if(right.lengthSqr() > 1.0e-9) {
			right = right.normalize();
			n = rotateAroundAxis(n, right, pitch);
			d = rotateAroundAxis(d, right, pitch);
		}
		
		d = d.subtract(n.scale(d.dot(n)));
		if(d.lengthSqr() < 1.0e-9) return;
		
		rotate(n.normalize(), d.normalize());
	}

	@Unique
	private static Vec3 rotateAroundAxis(Vec3 vec, Vec3 axis, double angle) {
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		return vec.scale(cos).add(axis.cross(vec).scale(sin)).add(axis.scale(axis.dot(vec) * (1.0 - cos)));
	}

	@Unique
	/* World-space bounding box of the window quad */
	private AABB windowBounds() {
		Vec3 o = origin();
		Vec3 x = localX().scale(pixelWidth());
		Vec3 y = localY().scale(pixelHeight());
		
		Vec3[] corners = new Vec3[] { o, o.add(x), o.add(x).add(y), o.add(y) };
		
		double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
		for(Vec3 c : corners) {
			minX = Math.min(minX, c.x); minY = Math.min(minY, c.y); minZ = Math.min(minZ, c.z);
			maxX = Math.max(maxX, c.x); maxY = Math.max(maxY, c.y); maxZ = Math.max(maxZ, c.z);
		}
		
		double pad = 0.02;
		return new AABB(minX - pad, minY - pad, minZ - pad, maxX + pad, maxY + pad, maxZ + pad);
	}

	@Unique
	private AABB windowBoundsAt(Vec3 pivotPos) {
		Vec3 saved = pivot;
		pivot = pivotPos;
		AABB box = windowBounds();
		pivot = saved;
		return box;
	}

	@Unique
	private long blockedSinceMillis = 0L;

	@Unique
	private long passThroughUntilMillis = 0L;

	@Unique
	/* Returns the nearest position (up or down) where the window does not intersect blocks.
	 * Both directions are checked, so a window under a tree moves down under the leaves
	 * instead of jumping above them.
	 */
	public Vec3 liftPointOutOfBlocks(Vec3 point, boolean preferDown) {
		Level level = Minecraft.getInstance().level;
		if(level == null) return point;
		if(isPassingThroughBlocks()) return point;
		if(level.noCollision(windowBoundsAt(point))) return point;
		
		final double step = 0.1;
		final int maxSteps = 40;
		
		double upDist = -1.0;
		for(int i = 1; i <= maxSteps; i++) {
			if(level.noCollision(windowBoundsAt(point.add(0, step * i, 0)))) {
				upDist = step * i;
				break;
			}
		}
		
		double downDist = -1.0;
		for(int i = 1; i <= maxSteps; i++) {
			if(level.noCollision(windowBoundsAt(point.add(0, -step * i, 0)))) {
				downDist = step * i;
				break;
			}
		}
		
		if(upDist < 0 && downDist < 0) return point;
		
		boolean useDown;
		if(upDist < 0) useDown = true;
		else if(downDist < 0) useDown = false;
		else if(Math.abs(upDist - downDist) < 1.0e-6) useDown = preferDown;
		else useDown = downDist < upDist;
		
		return point.add(0, useDown ? -downDist : upDist, 0);
	}

	@Unique
	public void resolveIntoFreeSpace(boolean preferDown) {
		pivot = liftPointOutOfBlocks(pivot, preferDown);
	}

	@Unique
	/* Tracks how long the window has been stuck inside blocks. After 2 seconds it may
	 * pass through blocks for a moment, so it can never get permanently stuck.
	 */
	public void resolveBlockCollisions() {
		Level level = Minecraft.getInstance().level;
		if(level == null) {
			blockedSinceMillis = 0L;
			return;
		}
		
		long now = System.currentTimeMillis();
		if(now < passThroughUntilMillis) {
			blockedSinceMillis = 0L;
			return;
		}
		
		if(level.noCollision(windowBounds())) {
			blockedSinceMillis = 0L;
			return;
		}
		
		if(blockedSinceMillis == 0L) blockedSinceMillis = now;
		if(now - blockedSinceMillis >= 2000L) {
			passThroughUntilMillis = now + 2000L;
			blockedSinceMillis = 0L;
		}
	}

	@Unique
	public boolean isPassingThroughBlocks() {
		return System.currentTimeMillis() < passThroughUntilMillis;
	}

	@Unique
	/* Push the window out of blocks, preferring the closest side */
	public void liftOutOfBlocks() {
		resolveIntoFreeSpace(false);
	}

	@Unique
	/* Rotate the window so that it faces the camera, with a smooth animation.
	 *
	 * Instead of interpolating the orientation vectors (which produces a temporary roll
	 * and makes the window look tilted), only the yaw and pitch angles are interpolated.
	 * The orientation is then rebuilt from those angles, so the window only ever turns
	 * left/right and up/down and its edges stay straight.
	 */
	public void orientToCamera(Camera camera, float dt) {
		Vec3 toCamera = camera.position().subtract(pivot);
		if(toCamera.lengthSqr() < 1.0e-6) return;
		
		Vec3 targetDir = toCamera.normalize();
		
		double targetYaw = Math.atan2(-targetDir.x, targetDir.z);
		double targetPitch = Math.asin(Math.clamp(targetDir.y, -1.0, 1.0));
		
		double safeDt = Math.clamp((double) dt, 0.0, 0.1);
		double k = 1.0 - Math.exp(-safeDt / BILLBOARD_TAU);
		
		// Ease back in after the hover pause instead of jumping to full speed
		if(lastResumeMillis != 0L) {
			double ramp = Math.clamp((System.currentTimeMillis() - lastResumeMillis) / 400.0, 0.0, 1.0);
			k *= ramp * ramp * (3.0 - 2.0 * ramp);
		}
		
		if(Double.isNaN(smoothedYaw)) {
			smoothedYaw = targetYaw;
			smoothedPitch = targetPitch;
		}
		else {
			smoothedYaw += wrapAngle(targetYaw - smoothedYaw) * k;
			smoothedPitch += (targetPitch - smoothedPitch) * k;
		}
		
		double cosPitch = Math.cos(smoothedPitch);
		Vec3 targetNormal = new Vec3(
				-Math.sin(smoothedYaw) * cosPitch,
				Math.sin(smoothedPitch),
				Math.cos(smoothedYaw) * cosPitch
		);
		if(targetNormal.lengthSqr() < 1.0e-9) return;
		targetNormal = targetNormal.normalize();
		
		/* Project the world down vector onto the window plane: extrasSelf() keeps the window
		 * upright (no roll) no matter how it is turned
		 */
		Vec3 targetDown = new Vec3(0, -1, 0).subtract(targetNormal.scale(-targetNormal.y));
		if(targetDown.lengthSqr() < 1.0e-6) return;
		targetDown = targetDown.normalize();
		
		applyingSmoothedOrientation = true;
		rotate(targetNormal, targetDown);
		applyingSmoothedOrientation = false;
	}

	@Unique
	private static double wrapAngle(double angle) {
		while(angle > Math.PI) angle -= Math.PI * 2.0;
		while(angle < -Math.PI) angle += Math.PI * 2.0;
		return angle;
	}

	@Unique
	/* Any external orientation change invalidates the smoothed angles */
	public void rotate(Vec3 normal, Vec3 down) {
		super.rotate(normal, down);
		if(!applyingSmoothedOrientation) {
			smoothedYaw = Double.NaN;
			smoothedPitch = Double.NaN;
		}
	}

	@Unique
	/* Adjust the follow distance (used by the mouse wheel while a window follows) */
	public void adjustFollowDistance(double delta) {
		followDistance = Math.clamp(followDistance + delta * 0.15d, 1.0d, 8.0d);
	}

	@Unique
	/* Called when follow mode is enabled. Locks the follow anchor direction relative
	 * to the player's current orientation, in world space, so it stays in place
	 * while the camera is turned.
	 */
	public void startFollowing() {
		followVelocity = Vec3.ZERO;
		followScale = 1.0f;
		refreshFollowAnchorFromCurrent();
		
		WaylandCraftSettings settings = WaylandCraft.instance.settings;
		this.followDistance = Math.clamp((double) settings.getFollowDistance(), 1.0d, 8.0d);
		
		LocalPlayer player = Minecraft.getInstance().player;
		if(player == null) {
			this.followAnchorDir = new Vec3(1, 0, 0);
			return;
		}
		
		double yaw = player.getYRot() * Mth.DEG_TO_RAD;
		Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
		
		String side = settings.getFollowSide();
		Vec3 dir;
		if("behind".equalsIgnoreCase(side)) {
			dir = forwardBody.reverse();
		}
		else if("left".equalsIgnoreCase(side)) {
			dir = rightBody.scale(-0.9).add(forwardBody.scale(FOLLOW_FORWARD_FACTOR));
		}
		else {
			dir = rightBody.scale(0.9).add(forwardBody.scale(FOLLOW_FORWARD_FACTOR));
		}
		
		if(dir.lengthSqr() < 1.0e-6) dir = new Vec3(1, 0, 0);
		this.followAnchorDir = dir.normalize();
	}

	@Unique
	/* Remember the current placement as the follow anchor (first person) */
	public void refreshFollowAnchorFromCurrent() {
		LocalPlayer player = Minecraft.getInstance().player;
		if(player == null) {
			this.followOffsetWorld = null;
			return;
		}
		
		this.followOffsetWorld = pivot.subtract(new Vec3(player.getX(), player.getY(), player.getZ()));
	}

	@Unique
	/* Keep the follow target away from the player, so windows never climb onto the player
	 * while walking or running.
	 */
	private static Vec3 clampAwayFromPlayer(Vec3 target) {
		LocalPlayer player = Minecraft.getInstance().player;
		if(player == null) return target;
		
		final double minDistance = 1.8;
		Vec3 horizontal = new Vec3(target.x - player.getX(), 0, target.z - player.getZ());
		if(horizontal.length() >= minDistance) return target;
		
		Vec3 dir = horizontal.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : horizontal.normalize();
		return new Vec3(player.getX() + dir.x * minDistance, target.y, player.getZ() + dir.z * minDistance);
	}

	@Unique
	/* World position the window should hover at.
	 *
	 *   first person - anchored to the player model (body frame), independent of the camera
	 *   third person - pushed to the side of the screen and scaled down, arranged in a grid
	 *                  so several followed windows do not overlap
	 *   front view   - placed behind the player model, away from the camera
	 */
	private Vec3 followTargetPosition(Camera camera, CameraType cameraType) {
		LocalPlayer player = Minecraft.getInstance().player;
		if(player == null) {
			return camera.position();
		}
		
		WaylandCraftSettings settings = WaylandCraft.instance.settings;
		Vec3 base = new Vec3(player.getX(), player.getY() + FOLLOW_BASE_HEIGHT, player.getZ());
		Vec3 camForward = new Vec3(camera.forwardVector()).normalize();
		Vec3 camUp = new Vec3(camera.upVector()).normalize();
		Vec3 camRight = camForward.cross(camUp);
		camRight = camRight.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : camRight.normalize();
		
		int columns = Math.max(1, settings.getFollowGridColumns());
		double spacing = Math.max(0.5, (double) settings.getFollowGridSpacing());
		int column = followSlot % columns;
		int row = followSlot / columns;
		double gridRight = (column - (columns - 1) / 2.0) * spacing;
		double gridUp = row * spacing;
		
		String side = settings.getFollowSide();
		double sideSign = "left".equalsIgnoreCase(side) ? -1.0 : ("behind".equalsIgnoreCase(side) ? 0.0 : 1.0);
		
		/* Corner grid: first slot is left-top, second left-bottom, then the right column. */
		int rowsPerColumn = Math.max(1, settings.getFollowGridColumns());
		int columnIndex = followSlot / rowsPerColumn;
		int rowIndex = followSlot % rowsPerColumn;
		double sideSignAuto = (columnIndex % 2 == 0) ? -1.0 : 1.0;
		double sideOut = followDistance * 1.2 + (columnIndex / 2) * spacing;
		double verticalOut = (rowIndex - (rowsPerColumn - 1) / 2.0) * spacing * 0.8;
		
		if(cameraType != CameraType.FIRST_PERSON && followManualOffset != null) {
			double yaw = Math.toRadians(player.getYRot());
			Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
			Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			Vec3 origin = new Vec3(player.getX(), player.getY(), player.getZ());
			return clampAwayFromPlayer(origin
					.add(rightBody.scale(followManualOffset.x))
					.add(0, followManualOffset.y, 0)
					.add(forwardBody.scale(followManualOffset.z)));
		}
		
		if(cameraType == CameraType.THIRD_PERSON_BACK) {
			if(settings.getFollowEdge()) {
				return clampAwayFromPlayer(base
						.add(camRight.scale(sideSignAuto * sideOut))
						.add(camForward.scale(followDistance * 0.35))
						.add(camUp.scale(verticalOut)));
			}
			
			return clampAwayFromPlayer(base
					.add(followAnchorDir.scale(followDistance))
					.add(camRight.scale((columnIndex - 0.5) * spacing))
					.add(new Vec3(0, FOLLOW_UP_OFFSET + verticalOut, 0)));
		}
		
		if(cameraType == CameraType.THIRD_PERSON_FRONT) {
			/* Camera looks at the player from the front, so "behind the model" is further along
			 * the camera's forward direction
			 */
			return clampAwayFromPlayer(base
					.add(camForward.scale(followDistance))
					.add(camRight.scale((columnIndex - 0.5) * spacing))
					.add(new Vec3(0, 0.3 + verticalOut, 0)));
		}
		
		/* First person: keep the window at the spot it had when follow mode was enabled
		 * (world-space offset from the player). Dragging it with X updates the anchor.
		 */
		if(followOffsetWorld != null) {
			return new Vec3(player.getX(), player.getY(), player.getZ()).add(followOffsetWorld);
		}
		
		double yaw = player.getYRot() * Mth.DEG_TO_RAD;
		Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
		double forwardOffset = "behind".equalsIgnoreCase(side) ? -followDistance : followDistance * FOLLOW_FORWARD_FACTOR;
		
		return base
				.add(rightBody.scale(followDistance * 0.9 * sideSign + gridRight))
				.add(forwardBody.scale(forwardOffset))
				.add(new Vec3(0, FOLLOW_UP_OFFSET + gridUp, 0));
	}

	@Unique
	/* Spring-follow the player, sliding along blocks */
	public void tickFollow(Camera camera, @Nullable Level level, float dt) {
		CameraType cameraType = Minecraft.getInstance().options.getCameraType();
		Vec3 target = followTargetPosition(camera, cameraType);
		
		// Lead the target a bit with the player's movement, so windows do not trail into the player
		if(Minecraft.getInstance().player != null) {
			target = target.add(Minecraft.getInstance().player.getDeltaMovement().scale(0.25));
		}
		
		// Do not let the spring pull the window into blocks
		target = liftPointOutOfBlocks(target, false);
		
		WaylandCraftSettings followSettings = WaylandCraft.instance.settings;
		float scalePercent;
		if(cameraType == CameraType.FIRST_PERSON) {
			scalePercent = 100.0f;
		}
		else if(cameraType == CameraType.THIRD_PERSON_FRONT) {
			scalePercent = Math.clamp((float) followSettings.getFollowFrontScalePercent(), 25.0f, 100.0f);
		}
		else {
			scalePercent = Math.clamp((float) followSettings.getFollowScalePercent(), 25.0f, 100.0f);
		}
		this.followScale = scalePercent / 100.0f;
		
		double safeDt = Math.clamp(dt, 0.0, 0.1);
		int steps = Math.max(1, (int) Math.ceil(safeDt / 0.008d));
		double sdt = safeDt / steps;
		
		for(int i = 0; i < steps; i++) {
			Vec3 accel = target.subtract(pivot).scale(FOLLOW_STIFFNESS).subtract(followVelocity.scale(FOLLOW_DAMPING));
			followVelocity = followVelocity.add(accel.scale(sdt));
			if(followVelocity.lengthSqr() > 400.0) followVelocity = followVelocity.normalize().scale(20.0);
			
			Vec3 next = pivot.add(followVelocity.scale(sdt));
			
			if(!isPassingThroughBlocks() && level != null && Minecraft.getInstance().player != null) {
				BlockHitResult hit = level.clip(new ClipContext(pivot, next, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
				if(hit.getType() == HitResult.Type.BLOCK) {
					Vec3 normal = hit.getDirection().getUnitVec3();
					
					// Slide along the wall: drop the velocity component going into the block
					double into = followVelocity.dot(normal);
					if(into < 0.0) followVelocity = followVelocity.subtract(normal.scale(into));
					
					next = hit.getLocation().add(normal.scale(0.05));
				}
			}
			
			pivot = next;
		}
		
		resolveBlockCollisions();
		
		// Following windows face the camera, unless the player is currently pointing at them
		if(orientationAllowed()) orientToCamera(camera, dt);
	}

	@Overwrite
	public void anchorToPosView(Vec3 pos, Vec3 look, Vec3 up) {
		this.pivot = pos.add(look.scale(this.anchorDistance));
		this.rotate(look.reverse(), up.reverse());
		this.attachState = AttachState.FREE;
	}

	@Overwrite
	public void tryAttachWalls(Vec3 pos, Vec3 view, float yRot, boolean snap) {
		BlockHitResult hitResult = Minecraft.getInstance().level.clip(new ClipContext(pos, pos.add(view.scale(32.0)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
		if(hitResult.getType() != HitResult.Type.BLOCK) return;
		
		Direction blockNormal = hitResult.getDirection();
		Direction viewDirection = Direction.fromYRot(yRot);
		
		this.pivot = hitResult.getLocation().add(blockNormal.getUnitVec3().scale(0.03));
		
		Vec3 normal = blockNormal.getUnitVec3();
		Vec3 down;
		
		if(snap) {
			double centerX = (double) Math.round(pivot.x * 2) / 2;
			double centerY = (double) Math.round(pivot.y * 2) / 2;
			double centerZ = (double) Math.round(pivot.z * 2) / 2;
			
			if(blockNormal.getAxis().equals(Axis.X)) {
				this.pivot = new Vec3(pivot.x, centerY, centerZ);
			}
			else if(blockNormal.getAxis().equals(Axis.Y)) {
				this.pivot = new Vec3(centerX, pivot.y, centerZ);
			}
			else if(blockNormal.getAxis().equals(Axis.Z)) {
				this.pivot = new Vec3(centerX, centerY, pivot.z);
			}
			
			Direction downDirection = Direction.DOWN;
			if(blockNormal.equals(Direction.UP)) {
				downDirection = viewDirection.getOpposite();
			}
			else if(blockNormal.equals(Direction.DOWN)) {
				downDirection = viewDirection;
			}
			down = downDirection.getUnitVec3();
		}
		else {
			if(blockNormal.getAxis() == Axis.Y) {
				down = new Vec3(-Mth.sin(yRot * Mth.DEG_TO_RAD), 0, Mth.cos(yRot * Mth.DEG_TO_RAD));
				down = down.scale(-blockNormal.getStepY());
			}
			else {
				down = new Vec3(0, -1, 0);
			}
		}
		
		this.rotate(normal, down);
		this.attachState = AttachState.WALL;
	}

	@Overwrite
	public void trySnapToOtherWindows(Vec3 pos, Vec3 view) {
		for(WindowDisplay display : WaylandCraft.instance.displays) {
			if(display == extrasSelf()) continue;
			if(!(display.window instanceof WLCToplevel)) continue;
			
			DisplayHitResult result = display.intersect(pos, view);
			if(result == null) continue;
			
			double gx = result.geometryLocal.x();
			double gy = result.geometryLocal.y();
			
			double w = display.width;
			double h = display.height;
			
			double cx = gx - w / 2;
			double cy = gy - h / 2;
			
			final double snapDistInner = Math.min(w / 2, h / 2) * 0.75;
			final double snapDistOuter = 300;
			final double snapDistInnerCorner = 100;
			final double margin = 30;
			
			double dx = Math.abs(cx) - w / 2;
			double dy = Math.abs(cy) - h / 2;
			
			boolean snapXCorner = dx > -snapDistInnerCorner && dx < snapDistOuter;
			boolean snapYCorner = dy > -snapDistInnerCorner && dy < snapDistOuter;
			
			// Corner snapping
			if(snapXCorner && snapYCorner) {
				rotate(display.normal(), display.down());
				Vec3 wx = display.localX().scale(cx < 0 ? -width - margin : w + margin);
				Vec3 wy = display.localY().scale(cy < 0 ? -height - margin : h + margin);
				moveOrigin(display.origin().add(wx).add(wy));
				this.attachState = AttachState.WINDOW;
				return;
			}
			
			boolean snapX = dx < snapDistOuter && dx > -snapDistInner;
			boolean snapY = dy < snapDistOuter && dy > -snapDistInner;
			
			// Top / bottom edge snapping
			if(snapY && gx >= 0 && gx <= w) {
				rotate(display.normal(), display.down());
				pivot = display.pivot.add(display.localY().scale(Math.signum(cy) * (height / 2 + h / 2 + margin)));
				this.attachState = AttachState.WINDOW;
				return;
			}
			
			// Left / right edge snapping
			if(snapX && gy >= 0 && gy <= h) {
				rotate(display.normal(), display.down());
				pivot = display.pivot.add(display.localX().scale(Math.signum(cx) * (width / 2 + w / 2 + margin)));
				this.attachState = AttachState.WINDOW;
				return;
			}
		}
	}
}
