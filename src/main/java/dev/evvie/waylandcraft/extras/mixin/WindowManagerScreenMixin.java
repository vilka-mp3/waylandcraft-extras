package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.Color;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;
import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.bridge.WLCAbstractWindow;
import dev.evvie.waylandcraft.bridge.WLCPopup;
import dev.evvie.waylandcraft.bridge.WLCSurface;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.bridge.WaylandCraftBridge;
import dev.evvie.waylandcraft.bridge.WaylandCraftBridge.Size;
import dev.evvie.waylandcraft.desktop.DesktopEntry;
import dev.evvie.waylandcraft.displays.AbstractWindowDisplay.AttachState;
import dev.evvie.waylandcraft.displays.WindowDisplay;
import dev.evvie.waylandcraft.grabs.WindowGrab;
import dev.evvie.waylandcraft.mixin.IMouseHandlerMixin;
import dev.evvie.waylandcraft.render.RenderUtils;
import dev.evvie.waylandcraft.render.WindowFramebuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.PopupScreen;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import dev.evvie.waylandcraft.gui.WindowManagerScreen.WindowElement;
import dev.evvie.waylandcraft.gui.WindowManagerScreen.WindowTree;
import dev.evvie.waylandcraft.gui.WindowManagerScreen.HoveredSurface;
import dev.evvie.waylandcraft.gui.WindowManagerScreen.ImplicitGrab;
import dev.evvie.waylandcraft.gui.WindowManagerScreen;
import dev.evvie.waylandcraft.gui.SelectorWidget;
import dev.evvie.waylandcraft.gui.GuiStyle;

@Mixin(WindowManagerScreen.class)
public abstract class WindowManagerScreenMixin extends Screen {
	protected WindowManagerScreenMixin(net.minecraft.network.chat.Component p0) {
		super(p0);
	}



	@Shadow
	native private void onGrabPressed(Button button);

	@Shadow
	native private void onHidePressed(Button button);

	@Shadow
	native private void onResizePressed(Button button);

	@Shadow
	native private void onPinPressed(Button button);

	@Shadow
	native private void onItemPressed(Button button);

	@Shadow
	native private void exitResizeMode();

	@Shadow
	native private void prepareToplevel(WLCToplevel toplevel);

	@Unique
	private WindowManagerScreen extrasSelf() {
		return (WindowManagerScreen)(Object)this;
	}

	@Shadow
	private WaylandCraft wlc;

	@Shadow
	private SelectorWidget<WLCToplevel> selector;

	@Shadow
	private ArrayList<Button> buttons;

	@Shadow
	private Button grabButton;

	@Shadow
	private Button resizeButton;

	@Shadow
	private Button hideButton;

	@Shadow
	private Button pinButton;

	@Shadow
	private Button itemButton;

	@Unique
	private Button killButton;

	@Unique
	private Button faceButton;

	@Shadow
	private Button helpButton;

	@Shadow
	private StringWidget captureModeMessage;

	@Shadow
	private ImageWidget captureModeSprite;

	@Shadow
	private boolean resizeMode;

	@Shadow
	private WLCToplevel resizeToplevel;

	@Shadow
	private double resizeLastX;

	@Shadow
	private double resizeLastY;

	@Shadow
	private int resizeWidth;

	@Shadow
	private int resizeHeight;

	@Final @Shadow
	// GUI parameters (in GUI scale coordinates!!)
	private int margin;

	@Final @Shadow
	private int leftMargin;

	@Final @Shadow
	private int topMargin;

	@Shadow
	private int areaWidth;

	@Shadow
	private int areaHeight;

	@Shadow
	private int guiScale;

	@Shadow
	private boolean captureModeEnabled;

	@Shadow
	private WLCToplevel focused;

	@Shadow
	private WLCToplevel lastFocused;

	@Shadow
	// All window elements currently displayed, sorted by depth from bottom-most (root) to top-most (last leaf)
	public ArrayList<WindowElement> windows;

	@Shadow
	private ImplicitGrab implicitGrab;

	@Overwrite
	protected void init() {
		areaWidth = width - margin - leftMargin;
		areaHeight = height - margin - topMargin;
		
		int buttonWidth = width / 3 - 5;
		int buttonHeight = 17;
		
		selector = new SelectorWidget<WLCToplevel>(leftMargin - 1, topMargin - 17, areaWidth + 2, 17) {
			public Component titleForElement(WLCToplevel element) {
				return Component.literal(Optional.ofNullable(element.title).or(() -> Optional.ofNullable(element.appID)).orElse(""));
			}
			
			public boolean elementDimColor(WLCToplevel element) {
				return !wlc.hasDisplayFor(element);
			}
			
			public @Nullable Identifier iconForElement(WLCToplevel element) {
				DesktopEntry entry = wlc.xdgManager.forAppId(element.appID);
				if(entry == null) return null;
				
				Identifier icon = entry.getIcon();
				if(icon == null) return null;
				
				return icon;
			}
		};
		addRenderableWidget(selector);
		
		grabButton = Button.builder(Component.translatable("waylandcraft.gui.grab"), extrasSelf()::onGrabPressed)
				.pos(width - buttonWidth - margin + 1, margin)
				.size(buttonWidth, buttonHeight)
				.build();
		buttons.add(grabButton);
		
		resizeButton = Button.builder(Component.translatable("waylandcraft.gui.resize"), extrasSelf()::onResizePressed)
				.pos(width / 2 - buttonWidth / 2, margin)
				.size(buttonWidth, buttonHeight)
				.build();
		buttons.add(resizeButton);
		
		Component fullscreenComponent = Component.translatable("waylandcraft.gui.capture_mode").withColor(ARGB.color(255, 0, 0));
		captureModeMessage = new StringWidget(leftMargin + 18, margin - 1, buttonWidth, buttonHeight, fullscreenComponent, font);
		captureModeSprite = ImageWidget.sprite(15, 15, Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "capture"));
		captureModeSprite.setPosition(leftMargin - 1, margin);
		
		hideButton = SpriteIconButton.builder(Component.translatable("waylandcraft.gui.hide"), extrasSelf()::onHidePressed, true)
				.sprite(Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "hide"), 15, 15)
				.size(22, 22)
				.build();
		hideButton.setPosition(3, topMargin);
		hideButton.setTooltip(Tooltip.create(Component.translatable("waylandcraft.gui.hide")));
		hideButton.setTooltipDelay(Duration.ofMillis(700));
		buttons.add(hideButton);
		
		pinButton = SpriteIconButton.builder(Component.translatable("waylandcraft.gui.pin"), extrasSelf()::onPinPressed, true)
				.sprite(Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "pin"), 15, 15)
				.size(22, 22)
				.build();
		pinButton.setPosition(3, topMargin + 30);
		pinButton.setTooltip(Tooltip.create(Component.translatable("waylandcraft.gui.pin")));
		pinButton.setTooltipDelay(Duration.ofMillis(700));
		buttons.add(pinButton);
		
		itemButton = SpriteIconButton.builder(Component.translatable("waylandcraft.gui.give_item"), extrasSelf()::onItemPressed, true)
				.sprite(Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "window"), 16, 16)
				.size(22, 22)
				.build();
		itemButton.setPosition(3, topMargin + 60);
		itemButton.setTooltip(Tooltip.create(Component.translatable("waylandcraft.gui.give_item")));
		itemButton.setTooltipDelay(Duration.ofMillis(700));
		buttons.add(itemButton);
		
		killButton = Button.builder(Component.translatable("waylandcraft.gui.kill"), extrasSelf()::onKillPressed)
				.pos(2, topMargin + 90)
				.size(44, 20)
				.build();
		killButton.setTooltip(Tooltip.create(Component.translatable("waylandcraft.gui.kill_tooltip")));
		killButton.setTooltipDelay(Duration.ofMillis(700));
		buttons.add(killButton);
		
		faceButton = Button.builder(Component.translatable("waylandcraft.gui.face"), extrasSelf()::onFacePressed)
				.pos(2, topMargin + 120)
				.size(44, 20)
				.build();
		faceButton.setTooltip(Tooltip.create(Component.translatable("waylandcraft.gui.face_tooltip")));
		faceButton.setTooltipDelay(Duration.ofMillis(700));
		buttons.add(faceButton);
		
		helpButton = SpriteIconButton.builder(Component.translatable("waylandcraft.gui.help"), extrasSelf()::onHelpPressed, true)
				.sprite(Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "help"), 15, 15)
				.size(22, 22)
				.build();
		helpButton.setPosition(3, height - 22 - margin);
		helpButton.setTooltip(Tooltip.create(Component.translatable("waylandcraft.gui.help")));
		helpButton.setTooltipDelay(Duration.ofMillis(700));
		buttons.add(helpButton);
		
		addRenderableWidget(grabButton);
		addRenderableWidget(resizeButton);
		addRenderableWidget(hideButton);
		addRenderableWidget(pinButton);
		addRenderableWidget(itemButton);
		addRenderableWidget(killButton);
		addRenderableWidget(faceButton);
		addRenderableWidget(helpButton);
		addRenderableWidget(captureModeMessage);
		addRenderableWidget(captureModeSprite);
		
		wlc.bridge.activateKeyboard();
	}

	@Unique
	/** Toggle billboard mode (window always faces the player) for the focused window. */
	private void onFacePressed(Button button) {
		if(focused == null) return;
		
		WindowDisplay display = wlc.getDisplay(focused);
		if(display == null) return;
		
		display.billboard = !display.billboard;
		if(display.billboard) display.attachState = AttachState.FREE;
	}

	@Unique
	/** Terminates the Wayland client that owns the focused window. */
	private void onKillPressed(Button button) {
		if(focused == null) return;
		
		wlc.killToplevel(focused);
	}

	@Overwrite
	private void onHelpPressed(Button button) {
		if(resizeMode) return;
		minecraft.setScreen(new PopupScreen.Builder(extrasSelf(), Component.translatable("waylandcraft.gui.help_title"))
				.addMessage(Component.translatable("waylandcraft.gui.help_message"))
				.addButton(Component.translatable("waylandcraft.gui.done"), (popup) -> popup.onClose())
				.build());
	}

	@Overwrite
	public void extractRenderState(GuiGraphicsExtractor context, int i, int j, float f) {
		super.extractBlurredBackground(context);
		
		GuiStyle.roundedBorder(context, leftMargin - 1, topMargin - 1, areaWidth + 2, areaHeight + 2, 10, GuiStyle.OUTLINE);
		
		guiScale = (int) Minecraft.getInstance().getWindow().getGuiScale();
		wlc.bridge.setOutputBounds(areaWidth * guiScale, areaHeight * guiScale);
		
		WLCToplevel[] toplevels = wlc.bridge.getMappedToplevels();
		selector.setEntries(toplevels);
		
		if(resizeMode && !resizeToplevel.isAlive()) {
			exitResizeMode();
		}
		
		WLCToplevel renderToplevel = null;
		lastFocused = focused;
		
		if(!resizeMode) {
			// Update focus to toplevel that has highest focus priority
			focused = wlc.bridge.getMostRecentFocus();
			wlc.bridge.focusSurface(focused);
			
			// Update selected toplevel in selector to currently focused toplevel, only if it changed
			if(selector.selection() == null || focused != lastFocused) {
				selector.select(focused);
			}
			
			// When the selection has changed, change the currently focused toplevel
			if(selector.selection() != focused) {
				focused = selector.selection();
				wlc.bridge.focusSurface(focused);
			}
			
			renderToplevel = focused;
		}
		else {
			focused = null;
			renderToplevel = resizeToplevel;
			
			wlc.bridge.focusSurface(null);
			setFocused(null); // Unfocus any widgets too
		}
		
		windows.clear();
		
		float guiScale = (float) Minecraft.getInstance().getWindow().getGuiScale();
		Matrix3x2fStack poseStack = context.pose();
		poseStack.pushMatrix();
		poseStack.scale(1 / guiScale, 1 / guiScale);
		
		if(renderToplevel != null) {
			prepareToplevel(renderToplevel);
			
			for(WindowElement element : windows) {
				WindowFramebuffer buf = element.window.getFramebuffer();
				if(buf == null) continue;
				
				int x = (int) element.x - buf.getXOff();
				int y = (int) element.y - buf.getYOff();
				int w = buf.getWidth();
				int h = buf.getHeight();
				
				RenderUtils.renderFramebuffer2D(context, buf, x, y, w, h);
			}
		}
		
		poseStack.popMatrix();
		
		buttons.forEach((b) -> b.setFocused(false));
		
		if(focused != null) {
			grabButton.active = true;
			resizeButton.active = true;
			hideButton.active = wlc.hasDisplayFor(focused);
			pinButton.active = true;
			itemButton.active = true;
			killButton.active = true;
			faceButton.active = wlc.getDisplay(focused) != null;
		}
		else {
			grabButton.active = false;
			resizeButton.active = false;
			hideButton.active = false;
			pinButton.active = false;
			itemButton.active = false;
			killButton.active = false;
			faceButton.active = false;
		}
		
		buttons.forEach((b) -> b.visible = true);
		selector.visible = true;
		
		boolean fullscreenWindowActive = focused != null && focused.fullscreen;
		captureModeMessage.visible = false;
		captureModeSprite.visible = false;
		
		if(fullscreenWindowActive && captureModeEnabled) {
			buttons.forEach((b) -> b.visible = false);
			selector.visible = false;
		}
		else if(captureModeEnabled) {
			captureModeMessage.visible = true;
			captureModeSprite.visible = true;
		}
		
		super.extractRenderState(context, i, j, f);
	}

	@Overwrite
	public boolean keyPressed(KeyEvent event) {
		if(event.key() == GLFW.GLFW_KEY_ESCAPE && !captureModeEnabled) {
			this.onClose();
			return true;
		}
		
		if(event.key() == GLFW.GLFW_KEY_Q && event.modifiers() == GLFW.GLFW_MOD_ALT) {
			captureModeEnabled = !captureModeEnabled;
			return true;
		}
		
		// Ctrl+Q closes, Ctrl+E minimizes the selected window
		if((event.modifiers() & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) == GLFW.GLFW_MOD_CONTROL && focused != null) {
			if(event.key() == GLFW.GLFW_KEY_Q) {
				wlc.killToplevel(focused);
				return true;
			}
			if(event.key() == GLFW.GLFW_KEY_E) {
				wlc.minimizeToplevel(focused);
				return true;
			}
		}
		
		if(resizeMode) return true;
		
		// Forward key press to currently focused widget
		if(getFocused() != null && getFocused().keyPressed(event)) return true;
		
		// Forward key press to current window
		if(focused != null) {
			int scancode = WaylandCraft.correctScancode(event.scancode());
			wlc.bridge.pressKey(scancode);
			return true;
		}
		
		return false;
	}
}
