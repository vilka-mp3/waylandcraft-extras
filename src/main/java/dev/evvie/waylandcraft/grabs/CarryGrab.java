package dev.evvie.waylandcraft.grabs;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.displays.WindowDisplay;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/* Pointer grab used when the player picks up a window with the "drag" key held.
 * The window follows the camera with a smooth animation while the key is held, and
 * stays where it was dropped once the key is released. Movement and mouse look are
 * not locked. Holding the left mouse button while carrying rotates the window.
 */
public class CarryGrab extends PointerGrab {
	
	private static final double SMOOTH_TAU = 0.06;
	
	public final WindowDisplay window;
	
	private Vec3 smoothPivot = null;
	private double smoothDistance = 2.0;
	private long lastNanos = 0L;

	/* The window stays exactly where it was when it was picked up. It only starts
	 * following the camera (and animating its distance) after the player actually
	 * moves, so taking a window never makes it jump. */
	private boolean frozen = true;
	private Vec3 frozenView = null;
	private Vec3 frozenPos = null;
	private double frozenAnchor = 0.0;
	
	private boolean rotating = false;
	private double rotateYawOffset = 0.0;
	private double rotatePitchOffset = 0.0;
	
	public CarryGrab(WindowDisplay window) {
		// No mouse button is bound to this grab: it ends when the key is released
		super(-1);
		this.window = window;
	}
	
	private void checkValid() throws GrabDroppedException {
		if(!window.isValid() || !wlc.displays.contains(window)) this.drop();
	}
	
	@Override
	public void init() throws GrabDroppedException {
		this.checkValid();
		
		// Keep the current distance to the camera so the window does not jump when picked up
		Vec3 cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().position();
		this.smoothDistance = Math.clamp(window.pivot.distanceTo(cameraPos), 0.5d, 20.0d);
		this.window.anchorDistance = this.smoothDistance;
		this.smoothPivot = window.pivot;
		this.lastNanos = System.nanoTime();
		
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		this.frozen = true;
		this.frozenView = new Vec3(camera.forwardVector()).normalize();
		this.frozenPos = camera.position();
		this.frozenAnchor = window.anchorDistance;
	}
	
	@Override
	public void release(boolean force) throws GrabDroppedException {
		window.liftOutOfBlocks();
		
		// Remember where the user put this application window
		WaylandCraft.instance.saveCurrentPlacement(window);
		
		// A followed window keeps following from the place it was dropped at
		if(window.following) window.refreshFollowAnchorFromCurrent();
	}
	
	@Override
	public void moveWorld(Vec3 pos, Vec3 view, Vec3 up, float yRot, float xRot) throws GrabDroppedException {
		this.checkValid();
		
		if(this.frozen) {
			Vec3 normalView = view.normalize();
			boolean looked = frozenView != null && normalView.dot(frozenView) < 0.9995;
			boolean walked = frozenPos != null && pos.distanceToSqr(frozenPos) > 0.0025;
			boolean scrolled = Math.abs(window.anchorDistance - frozenAnchor) > 1.0e-4;
			if(!looked && !walked && !scrolled) {
				// Keep the window in place, only allow manual rotation with the left button
				window.rotate(normalView.reverse(), up.reverse());
				window.applyRotationOffsets(rotateYawOffset, rotatePitchOffset);
				return;
			}
			this.frozen = false;
			this.smoothPivot = window.pivot;
			this.smoothDistance = Math.clamp(window.pivot.distanceTo(pos), 0.5d, 20.0d);
			this.window.anchorDistance = this.smoothDistance;
		}
		
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.016 : (now - lastNanos) / 1.0e9d;
		lastNanos = now;
		dt = Math.clamp(dt, 0.001d, 0.1d);
		
		double alpha = 1.0 - Math.exp(-dt / SMOOTH_TAU);
		
		this.smoothDistance += (window.anchorDistance - this.smoothDistance) * alpha;
		Vec3 target = pos.add(view.scale(this.smoothDistance));
		
		if(smoothPivot == null) smoothPivot = target;
		smoothPivot = smoothPivot.add(target.subtract(smoothPivot).scale(alpha));
		
		window.pivot = smoothPivot;
		window.rotate(view.reverse(), up.reverse());
		window.applyRotationOffsets(rotateYawOffset, rotatePitchOffset);
		
		boolean altDown = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_ALT);
		boolean ctrlDown = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL);
		if(altDown) {
			window.tryAttachWalls(pos, view, yRot, ctrlDown);
			smoothPivot = window.pivot;
		}
		else if(ctrlDown) {
			window.trySnapToOtherWindows(pos, view);
			smoothPivot = window.pivot;
		}
		
		window.resolveIntoFreeSpace(true);
		window.resolveBlockCollisions();
		smoothPivot = window.pivot;
	}
	
	@Override
	public void onScroll(double scrollX, double scrollY) throws GrabDroppedException {
		this.checkValid();
		window.adjustAnchorDistance(scrollY);
	}
	
	/* Left mouse button is held: mouse movement rotates the window instead of the camera */
	public boolean isRotating() {
		return rotating;
	}
	
	public void setRotating(boolean rotating) {
		this.rotating = rotating;
		if(rotating) {
			// Manual rotation must stick, so stop following the camera
			window.billboard = false;
		}
	}
	
	public void addRotation(double dx, double dy) {
		this.rotateYawOffset = Math.clamp(this.rotateYawOffset - dx * 0.4, -180.0, 180.0);
		this.rotatePitchOffset = Math.clamp(this.rotatePitchOffset + dy * 0.4, -180.0, 180.0);
	}
	
}
