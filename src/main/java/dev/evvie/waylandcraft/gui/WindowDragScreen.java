package dev.evvie.waylandcraft.gui;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.extras.ExtrasLang;
import dev.evvie.waylandcraft.displays.WindowDisplay;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/* Third-person window dragging.
 *
 * Opened with a key while in third person: the world stays visible, the cursor
 * can drag real application windows around, and every dropped window remembers
 * its place. First person is not affected (the screen refuses to open there).
 */
public class WindowDragScreen extends Screen {
	
	private final WaylandCraft wlc;
	
	private WindowDisplay dragging;
	private WindowDisplay hovered;
	private boolean draggingWasFollowing = false;
	private double prevMouseX;
	private double prevMouseY;
	
	private int resizeSignX = 0;
	private int resizeSignY = 0;
	private double startThirdScale = 1.0;

	/* Colour coded feedback for the last size / distance change */
	private long sizeFeedbackUntil = 0L;
	private int sizeFeedbackDir = 0;
	private long distanceFeedbackUntil = 0L;
	private int distanceFeedbackDir = 0;
	private WindowDisplay feedbackDisplay = null;
	private WindowDisplay distanceTracked = null;
	private boolean wasBillboard = false;
	private double resizeStartMouseX = 0.0;
	private double resizeStartMouseY = 0.0;
	private double resizeStartScreenW = 1.0;
	private double resizeStartScreenH = 1.0;
	
	public WindowDragScreen(WaylandCraft wlc) {
		super(Component.translatable("waylandcraft.gui.window_drag"));
		this.wlc = wlc;
	}
	
	@Override
	public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
		// Keep the third-person view visible
	}
	
	@Override
	public boolean isPauseScreen() {
		return false;
	}
	
	@Override
	public void tick() {
		super.tick();
		if(Minecraft.getInstance().player != null) {
			Minecraft.getInstance().player.setDeltaMovement(Vec3.ZERO);
		}
	}
	
	/* --- projection --- */
	
	private double[] project(Camera camera, Vec3 point) {
		Vec3 forward = new Vec3(camera.forwardVector()).normalize();
		Vec3 up = new Vec3(camera.upVector()).normalize();
		Vec3 right = forward.cross(up);
		if(right.lengthSqr() < 1.0e-6) return null;
		right = right.normalize();
		
		Vec3 rel = point.subtract(camera.position());
		double depth = rel.dot(forward);
		if(depth < 0.2) return null;
		
		double fov = camera.getFov() > 1.0f ? camera.getFov() : 70.0f;
		double focal = (height / 2.0) / Math.tan(Math.toRadians(fov) / 2.0);
		double scale = focal / depth;
		return new double[] {
			width / 2.0 + rel.dot(right) * scale,
			height / 2.0 - rel.dot(up) * scale,
			scale
		};
	}
	
	private double[][] screenQuad(WindowDisplay display) {
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vec3 origin = display.origin();
		Vec3 x = display.localX().scale(display.pixelWidth());
		Vec3 y = display.localY().scale(display.pixelHeight());
		
		Vec3[] corners = { origin, origin.add(x), origin.add(x).add(y), origin.add(y) };
		double[][] screen = new double[4][];
		for(int i = 0; i < 4; i++) {
			double[] p = project(camera, corners[i]);
			if(p == null) return null;
			screen[i] = new double[] { p[0], p[1] };
		}
		return screen;
	}
	
	private static boolean inside(double[][] quad, double mouseX, double mouseY) {
		int crossings = 0;
		for(int i = 0; i < 4; i++) {
			double[] a = quad[i];
			double[] b = quad[(i + 1) % 4];
			if((a[1] > mouseY) != (b[1] > mouseY)) {
				double tx = a[0] + (mouseY - a[1]) / (b[1] - a[1]) * (b[0] - a[0]);
				if(tx > mouseX) crossings++;
			}
		}
		return (crossings % 2) == 1;
	}
	
	private WindowDisplay displayAt(double mouseX, double mouseY) {
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		WindowDisplay best = null;
		double bestDepth = Double.MAX_VALUE;
		for(WindowDisplay display : new java.util.ArrayList<>(wlc.displays)) {
			double[][] quad;
			try {
				quad = screenQuad(display);
			}
			catch(RuntimeException e) {
				continue;
			}
			if(quad == null) continue;
			if(!inside(quad, mouseX, mouseY)) continue;
			
			double depth = camera.position().distanceTo(display.pivot);
			if(depth < bestDepth) {
				bestDepth = depth;
				best = display;
			}
		}
		return best;
	}
	
	/* --- rendering --- */
	
	@Override
	public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
		hovered = displayAt(mouseX, mouseY);
		
		for(WindowDisplay display : new java.util.ArrayList<>(wlc.displays)) {
			double[][] quad;
			try {
				quad = screenQuad(display);
			}
			catch(RuntimeException e) {
				continue;
			}
			if(quad == null) continue;
			
			boolean active = display == dragging;
			boolean isHovered = display == hovered;
			if(!active && !isHovered) continue;
			
			int color = active ? ARGB.color(0xFF, 0x8A, 0xB4, 0xFF) : ARGB.color(0xAA, 0xFF, 0xFF, 0xFF);
			outline(context, quad, color);
		}
		
		Component hint = Component.literal(ExtrasLang.tr(
				"Drag: move  |  edge: resize  |  wheel: size  |  Ctrl+wheel: distance  |  Esc: done",
				"Тащи — перенос  |  край — размер  |  колесо — размер  |  Ctrl+колесо — дистанция  |  Esc — готово"));
		context.text(font, hint, width / 2 - font.width(hint) / 2, height - 28, ARGB.color(0xDD, 0xFF, 0xFF, 0xFF));

		WindowDisplay shown = dragging != null ? dragging : (hovered != null ? hovered : feedbackDisplay);
		if(shown != null) {
			long now = System.currentTimeMillis();
			int green = ARGB.color(0xFF, 0x55, 0xFF, 0x55);
			int red = ARGB.color(0xFF, 0xFF, 0x5A, 0x5A);
			int cyan = ARGB.color(0xFF, 0x55, 0xD8, 0xFF);
			int orange = ARGB.color(0xFF, 0xFF, 0xAA, 0x33);
			int white = ARGB.color(0xFF, 0xE8, 0xE8, 0xE8);

			// The distance line shows the stored distance and is picked up once per window,
			// so moving the player or the window does not make the number jump around
			if(shown != distanceTracked) {
				distanceTracked = shown;
				if(Minecraft.getInstance().player != null) {
					double actual = shown.pivot.distanceTo(Minecraft.getInstance().player.position().add(0, 1.2, 0));
					shown.anchorDistance = Math.clamp(actual, 0.5d, 20.0d);
				}
			}

			boolean sizeActive = now < sizeFeedbackUntil;
			int sizeColor = sizeActive ? (sizeFeedbackDir > 0 ? green : red) : white;
			String sizeText = String.format(ExtrasLang.tr("size x%.2f", "размер x%.2f"), shown.zoom * shown.thirdScale)
					+ (sizeActive ? (sizeFeedbackDir > 0 ? ExtrasLang.tr("  BIGGER", "  БОЛЬШЕ") : ExtrasLang.tr("  SMALLER", "  МЕНЬШЕ")) : "");
			Component sizeLine = Component.literal(sizeText);
			context.text(font, sizeLine, width / 2 - font.width(sizeLine) / 2, height - 52, sizeColor);

			boolean distanceActive = now < distanceFeedbackUntil;
			int distanceColor = distanceActive ? (distanceFeedbackDir > 0 ? orange : cyan) : white;
			String distanceText = String.format(ExtrasLang.tr("distance %.2f", "дистанция %.2f"), shown.anchorDistance)
					+ (distanceActive ? (distanceFeedbackDir > 0 ? ExtrasLang.tr("  FURTHER", "  ДАЛЬШЕ") : ExtrasLang.tr("  CLOSER", "  БЛИЖЕ")) : "");
			Component distanceLine = Component.literal(distanceText);
			context.text(font, distanceLine, width / 2 - font.width(distanceLine) / 2, height - 64, distanceColor);
		}
	}
	
	private static void outline(GuiGraphicsExtractor context, double[][] quad, int color) {
		for(int i = 0; i < 4; i++) {
			int j = (i + 1) % 4;
			double x1 = quad[i][0];
			double y1 = quad[i][1];
			double x2 = quad[j][0];
			double y2 = quad[j][1];
			double dx = x2 - x1;
			double dy = y2 - y1;
			double length = Math.sqrt(dx * dx + dy * dy);
			int steps = (int) length;
			for(int s = 0; s <= steps; s++) {
				double t = steps == 0 ? 0.0 : s / (double) steps;
				int px = (int) Math.round(x1 + dx * t);
				int py = (int) Math.round(y1 + dy * t);
				context.fill(px, py, px + 1, py + 1, color);
			}
		}
	}
	
	/* --- input --- */
	
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if(event.button() != 0) return true;
		
		WindowDisplay display = displayAt(event.x(), event.y());
		if(display != null) {
			dragging = display;
			dragging.manualDragging = true;
			prevMouseX = event.x();
			prevMouseY = event.y();
			
			// Edge detection: pulling an edge changes the shape of the window
			double[][] quad = screenQuad(display);
			resizeSignX = 0;
			resizeSignY = 0;
			if(quad != null) {
				double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
				double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
				for(double[] point : quad) {
					minX = Math.min(minX, point[0]);
					maxX = Math.max(maxX, point[0]);
					minY = Math.min(minY, point[1]);
					maxY = Math.max(maxY, point[1]);
				}
				double edge = 9.0;
				boolean withinY = event.y() >= minY - edge && event.y() <= maxY + edge;
				boolean withinX = event.x() >= minX - edge && event.x() <= maxX + edge;
				if(withinY && event.x() - minX <= edge) resizeSignX = -1;
				else if(withinY && maxX - event.x() <= edge) resizeSignX = 1;
				if(withinX && event.y() - minY <= edge) resizeSignY = -1;
				else if(withinX && maxY - event.y() <= edge) resizeSignY = 1;
				
				resizeStartScreenW = Math.max(4.0, maxX - minX);
				resizeStartScreenH = Math.max(4.0, maxY - minY);
			}
			
			startThirdScale = display.thirdScale;
			wasBillboard = display.billboard;
			display.billboard = true;
			resizeStartMouseX = event.x();
			resizeStartMouseY = event.y();
			
			// Freeze follow while dragging, otherwise the follow spring pulls the
			// window back to its old spot (the "magnet" effect)
			draggingWasFollowing = display.following;
			display.following = false;
		}
		return true;
	}
	
	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if(dragging == null) return true;
		if(dragging.following) dragging.following = false;
		
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vec3 forward = new Vec3(camera.forwardVector()).normalize();
		Vec3 up = new Vec3(camera.upVector()).normalize();
		Vec3 right = forward.cross(up).normalize();
		
		double depth = Math.max(0.4, camera.position().distanceTo(dragging.pivot));
		double fov = camera.getFov() > 1.0f ? camera.getFov() : 70.0f;
		double focal = (height / 2.0) / Math.tan(Math.toRadians(fov) / 2.0);
		double blocksPerPixel = depth / focal;
		
		double dx = event.x() - prevMouseX;
		double dy = event.y() - prevMouseY;
		prevMouseX = event.x();
		prevMouseY = event.y();
		
		if(resizeSignX != 0 || resizeSignY != 0) {
			double totalDx = event.x() - resizeStartMouseX;
			double totalDy = event.y() - resizeStartMouseY;
			
			double factor;
			if(resizeSignX != 0) {
				factor = 1.0 + resizeSignX * totalDx / resizeStartScreenW;
			}
			else {
				factor = 1.0 + resizeSignY * totalDy / resizeStartScreenH;
			}
			// Uniform resize, exactly like outside the editor: the window just gets bigger/smaller
			dragging.thirdScale = (float) Math.clamp(startThirdScale * factor, 0.15, 4.0);
			return true;
		}
		
		dragging.pivot = dragging.pivot
				.add(right.scale(dx * blocksPerPixel))
				.add(up.scale(-dy * blocksPerPixel));
		return true;
	}
	
	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if(dragging != null) {
			dragging.resolveIntoFreeSpace(true);
			
			// Remember the body-frame offset so follow mode (R) keeps exactly this place
			if(Minecraft.getInstance().player != null) {
				Vec3 delta = dragging.pivot.subtract(Minecraft.getInstance().player.position());
				double yaw = Math.toRadians(Minecraft.getInstance().player.getYRot());
				Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
				Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
				dragging.followManualOffset = new Vec3(delta.dot(rightBody), delta.y, delta.dot(forwardBody));
			}
			
			// Return to follow mode, but now anchored to the new spot
			if(draggingWasFollowing) {
				dragging.following = true;
				dragging.refreshFollowAnchorFromCurrent();
			}
			draggingWasFollowing = false;
			dragging.manualDragging = false;
			dragging.billboard = wasBillboard;
			resizeSignX = 0;
			resizeSignY = 0;
			wlc.saveCurrentPlacement(dragging);
			dragging = null;
		}
		return true;
	}
	
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		WindowDisplay display = displayAt(mouseX, mouseY);
		if(display != null) {
			boolean ctrl = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
					|| InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
			
			if(ctrl) {
				// Ctrl + wheel changes the stored distance of the window and moves it there
				distanceFeedbackUntil = System.currentTimeMillis() + 1200L;
				feedbackDisplay = display;
				double step = scrollY * 0.5;
				if(display != distanceTracked) {
					distanceTracked = display;
					if(Minecraft.getInstance().player != null) {
						double actual = display.pivot.distanceTo(Minecraft.getInstance().player.position().add(0, 1.2, 0));
						display.anchorDistance = Math.clamp(actual, 0.5d, 20.0d);
					}
				}
				double target = Math.clamp(display.anchorDistance + step, 0.5d, 20.0d);
				if(display.following) {
					if(display.followManualOffset == null && Minecraft.getInstance().player != null) {
						Vec3 delta = display.pivot.subtract(Minecraft.getInstance().player.position());
						double yaw = Math.toRadians(Minecraft.getInstance().player.getYRot());
						Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
						Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
						display.followManualOffset = new Vec3(delta.dot(rightBody), delta.y, delta.dot(forwardBody));
					}
					if(display.followManualOffset != null) {
						display.followManualOffset = display.followManualOffset.add(0, 0, step);
					}
				}
				else if(Minecraft.getInstance().player != null) {
					Vec3 playerPos = Minecraft.getInstance().player.position().add(0, 1.2, 0);
					Vec3 dir = display.pivot.subtract(playerPos);
					if(dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, 0, 1);
					display.pivot = playerPos.add(dir.normalize().scale(target));
				}
				display.anchorDistance = target;
				distanceFeedbackDir = step >= 0 ? 1 : -1;
			}
			else {
				// Size changes in the third-person editor stay in third person and are saved
				display.resizeThirdPersonBy(Math.pow(1.1, scrollY));
				sizeFeedbackUntil = System.currentTimeMillis() + 1200L;
				sizeFeedbackDir = scrollY > 0 ? 1 : -1;
				feedbackDisplay = display;
			}
			wlc.saveCurrentPlacement(display);
		}
		return true;
	}
	
	@Override
	public boolean keyPressed(KeyEvent event) {
		if(event.key() == GLFW.GLFW_KEY_ESCAPE) {
			onClose();
			return true;
		}
		return true;
	}
	
}
