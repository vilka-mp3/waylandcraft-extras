package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.evvie.waylandcraft.bridge.WLCAbstractWindow;
import dev.evvie.waylandcraft.bridge.WLCAbstractWindow.SurfaceGeometry;
import dev.evvie.waylandcraft.bridge.WLCPopup;
import dev.evvie.waylandcraft.bridge.WLCSurface;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.bridge.WaylandCraftBridge;
import dev.evvie.waylandcraft.bridge.WaylandCraftBridge.Size;
import dev.evvie.waylandcraft.bridge.WaylandCraftNativeLibLoader;
import dev.evvie.waylandcraft.desktop.XDGDesktopManager;
import dev.evvie.waylandcraft.displays.AbstractWindowDisplay.AttachState;
import dev.evvie.waylandcraft.displays.WindowDisplay;
import dev.evvie.waylandcraft.displays.WindowDisplay.DisplayHitResult;
import dev.evvie.waylandcraft.extras.AppInfo;
import dev.evvie.waylandcraft.extras.ExtrasOptions;
import dev.evvie.waylandcraft.extras.ExtrasIconRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.evvie.waylandcraft.render.RenderUtils;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import dev.evvie.waylandcraft.extras.ExtrasLang;
import dev.evvie.waylandcraft.grabs.CarryGrab;
import dev.evvie.waylandcraft.grabs.DNDGrab;
import dev.evvie.waylandcraft.grabs.MoveGrab;
import dev.evvie.waylandcraft.grabs.PointerGrabMap;
import dev.evvie.waylandcraft.grabs.PointerGrabMap.ImplicitGrab;
import dev.evvie.waylandcraft.grabs.ResizeGrab;
import dev.evvie.waylandcraft.gui.AppLauncherScreen;
import dev.evvie.waylandcraft.gui.WaylandHudRenderer;
import dev.evvie.waylandcraft.gui.WindowDragScreen;
import dev.evvie.waylandcraft.gui.WindowManagerScreen;
import dev.evvie.waylandcraft.item.WindowHandle;
import dev.evvie.waylandcraft.item.WindowItem;
import dev.evvie.waylandcraft.item.WindowItemManager;
import dev.evvie.waylandcraft.render.WindowInHandRenderer;
import dev.evvie.waylandcraft.render.WindowInItemFrameRenderer;
import dev.evvie.waylandcraft.render.model.WindowItemModel;
import dev.evvie.waylandcraft.settings.WaylandCraftSettings;
import dev.evvie.waylandcraft.settings.WaylandCraftSettingsManager;
import dev.evvie.waylandcraft.utils.CursorShape;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import dev.evvie.waylandcraft.WaylandCraft.KeyboardCaptureMode;
import dev.evvie.waylandcraft.WaylandCraft.PointerCapture;
import dev.evvie.waylandcraft.WaylandCraft.LockedPointerCapture;
import dev.evvie.waylandcraft.WaylandCraft.MotionPointerCapture;
import dev.evvie.waylandcraft.WaylandCraft.PointerCaptureOverlay;
import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.ClipboardBridge;

import dev.evvie.waylandcraft.extras.ExtrasLayoutApi;
import dev.evvie.waylandcraft.settings.ExtrasSettings;

@Mixin(WaylandCraft.class)
public abstract class WaylandCraftMixin implements ExtrasLayoutApi {
	@Shadow
	native private void registerSettingsResponders();

	@Shadow
	native public ItemStack getPlayerUseWindowItem();

	@Shadow
	native private void registerRequestHandlers();

	@Shadow
	native public void enableKeyboardCapture(boolean hardCapture);

	@Shadow
	native public void disableKeyboardCapture();

	@Shadow
	native private void onClientDisconnect(ClientPacketListener listener, Minecraft minecraft);

	@Shadow
	native public static WLCToplevel getToplevel(ItemStack item);

	@Shadow
	native private void addWindowItemTooltip(ItemStack itemStack, TooltipContext ctx, TooltipFlag flag, List<Component> list);

	@Shadow
	native private void updateOutputSize(boolean inWMScreen);

	@Shadow
	native public WindowDisplay getDisplay(WLCAbstractWindow window);

	@Shadow
	native public boolean hasDisplayFor(WLCAbstractWindow window);

	@Shadow
	native public void disablePointerCapture();

	@Shadow
	native private boolean canStartInteracting();

	@Shadow
	native private void anchorToParent(WLCPopup popup);

	@Unique
	private WaylandCraft extrasSelf() {
		return (WaylandCraft)(Object)this;
	}

	@Final @Shadow
	private static KeyMapping.Category KEYBIND_CATEGORY;

	@Shadow
	public static WaylandCraft instance;

	@Shadow
	public static boolean fallbackMode;

	@Shadow
	public WaylandCraftSettingsManager settingsManager;

	@Shadow
	public WaylandCraftSettings settings;

	@Shadow
	public WaylandCraftBridge bridge;

	@Shadow
	public String waylandSocket;

	@Unique
	private ClipboardBridge clipboardBridge;

	@Shadow
	public @Nullable String x11Display;

	@Shadow
	public ArrayList<WindowDisplay> displays;

	@Shadow
	public boolean overridePickBlock;

	@Shadow
	public HitResult trueGameHitResult;

	@Shadow
	public WLCToplevel pinnedToplevel;

	@Shadow
	public WLCSurface dndIcon;

	@Shadow
	public WindowItemManager itemManager;

	@Shadow
	public XDGDesktopManager xdgManager;

	@Shadow
	public KeyMapping keyOpenScreen;

	@Shadow
	public KeyMapping keyOpenAppLauncher;

	@Shadow
	public KeyMapping keyCaptureKeyboard;

	@Unique
	public KeyMapping keyDragWindow;

	@Unique
	public KeyMapping keyFollowWindow;

	@Unique
	public KeyMapping keyMoveWindow3rd;

	@Unique
	private long lastFrameNanos = 0L;

	@Shadow
	public WindowInHandRenderer windowInHandRenderer;

	@Shadow
	public WindowInItemFrameRenderer windowInItemFrameRenderer;

	@Shadow
	public WaylandHudRenderer hudRenderer;

	@Shadow
	public PointerGrabMap pointerGrabs;

	@Shadow
	// HitResult of currently hovered WindowDisplay
	// Only non-null, when no exclusive pointer grabs are currently active
	public DisplayHitResult hoveredDisplay;

	@Unique
	private WindowDisplay hoverFocusCandidate = null;

	@Unique
	private long hoverFocusSince = 0L;

	@Unique
	private boolean hoverFocusApplied = false;

	@Shadow
	public KeyboardCaptureMode keyboardCaptureMode;

	@Shadow
	public PointerCapture pointerCapture;

	@Shadow
	private boolean playerWasUsingWindowItem;

	@Unique
	private @Nullable WindowDisplay lastItemDisplay = null;

	@Shadow
	public @Nullable CursorShape cursorShape;

	@Overwrite
	public void onInitializeClient() {
		WaylandCraftCommon.LOGGER.info("Initializing WaylandCraft");
		
		instance = extrasSelf();
		WaylandCraftCommon.LOGGER.info("Extras state on init: distanceTargets=" + (extrasDistanceTargets != null)
				+ ", zoomTargets=" + (extrasZoomTargets != null) + ", tracers=" + (extrasTracers != null)
				+ ", orbit=" + (extrasOrbitPositions != null));
		extrasEnsureState();
		
		keyOpenScreen = KeyMappingHelper.registerKeyMapping(new KeyMapping("waylandcraft.key.windowManager", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, KEYBIND_CATEGORY));
		keyOpenAppLauncher = KeyMappingHelper.registerKeyMapping(new KeyMapping("waylandcraft.key.appLauncher", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, KEYBIND_CATEGORY));
		keyCaptureKeyboard = KeyMappingHelper.registerKeyMapping(new KeyMapping("waylandcraft.key.captureKeyboard", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KEYBIND_CATEGORY));
		keyDragWindow = KeyMappingHelper.registerKeyMapping(new KeyMapping("waylandcraft.key.dragWindow", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, KEYBIND_CATEGORY));
		keyFollowWindow = KeyMappingHelper.registerKeyMapping(new KeyMapping("waylandcraft.key.followWindow", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, KEYBIND_CATEGORY));
		keyMoveWindow3rd = KeyMappingHelper.registerKeyMapping(new KeyMapping("waylandcraft.key.moveWindow3rd", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, KEYBIND_CATEGORY));
		
		WindowItemModel.register();
		
		settingsManager = new WaylandCraftSettingsManager(extrasSelf());
		
		fallbackMode = WaylandCraftNativeLibLoader.fallbackMode;
		if(fallbackMode) {
			WaylandCraftCommon.LOGGER.error("Invalid platform detected! Most mod features will be disabled");
			return;
		}
		
		LevelRenderEvents.COLLECT_SUBMITS.register(extrasSelf()::renderWorld);
		LevelRenderEvents.END_EXTRACTION.register(extrasSelf()::updateWorld);
		ClientTickEvents.END_CLIENT_TICK.register(extrasSelf()::onClientTick);
		ClientPlayConnectionEvents.JOIN.register(extrasSelf()::onClientJoin);
		ClientPlayConnectionEvents.DISCONNECT.register(extrasSelf()::onClientDisconnect);
		ItemTooltipCallback.EVENT.register(extrasSelf()::addWindowItemTooltip);
		ItemTooltipCallback.EVENT.register((stack, tooltipContext, flag, lines) -> {
			try {
				// The base mod prints the raw window handle and owner UUID on window
				// items; the add-on replaces them with a compact summary.
				if(WaylandCraft.getToplevel(stack) != null) {
					lines.removeIf(line -> {
						String text = line.getString();
						return text.startsWith("Handle 0x") || text.startsWith("Owner ");
					});
				}
				if(ExtrasOptions.appTooltips) AppInfo.appendTooltip(stack, lines);
			}
			catch(Throwable ignored) {}
		});
		ClientTickEvents.START_CLIENT_TICK.register(itemManager);
		
		WaylandCraftCommon.instance.windowItemInteractionProvider = itemManager;
		
		hudRenderer.register();
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Identifier.fromNamespaceAndPath("waylandcraft_extras", "carry-overlay"), (context, delta) -> extrasRenderCarryHud(context, delta));
	}

	@Overwrite
	/* Update bridge and clients. May be called at any state of the game, even outside of a level
	 * Called after game render in Minecraft::runTick
	 */
	public void update() {
		extrasEnsureState();
		if(fallbackMode) return;
		
		if(bridge == null) {
			bridge = WaylandCraftBridge.start();
			waylandSocket = bridge.getSocket();
			
			clipboardBridge = new ClipboardBridge(extrasSelf());
			clipboardBridge.start();
			x11Display = bridge.getX11Display();
			xdgManager = new XDGDesktopManager(extrasSelf());
			registerSettingsResponders();
			registerRequestHandlers();
			settingsManager.loadKeymap();
			
			WaylandCraftCommon.LOGGER.info("Wayland server started on " + waylandSocket);
			WaylandCraftCommon.LOGGER.info("Xwayland started on " + x11Display);
		}
		if(bridge.isActive()) bridge.update();
	}

	@Overwrite
	public void renderWorld(LevelRenderContext ctx) {
		extrasEnsureState();
		if(bridge == null) return;
		
		// Second-person orbit replaces real windows with their inventory-style icons.
		// The icons live in their own memory: the real window placement is never moved
		// while the orbit is shown, so leaving it returns the windows exactly where
		// they were and the orbit cannot leak into the saved camera layouts.
		boolean orbit = extrasOrbitActive();
		if(orbit != extrasOrbitWasActive) {
			extrasOrbitWasActive = orbit;
			extrasOrbitPositions.clear();
			extrasTracers.clear();
		}
		float iconSize = (float) Math.clamp(ExtrasOptions.orbitIconSize, 20, 400) / 100.0f;
		Vec3 orbitCenter = orbit ? extrasOrbitCenter() : null;
		long now = System.currentTimeMillis();
		// Only the windows that follow the player (toggled with R) take part in the
		// orbit; every other window stays a normal window in the front view.
		java.util.List<WindowDisplay> orbitDisplays = orbit ? extrasOrbitDisplays() : null;
		int orbitCount = orbitDisplays == null ? 0 : orbitDisplays.size();
		for(WindowDisplay display : displays) {
			int orbitIndex = orbitDisplays == null ? -1 : orbitDisplays.indexOf(display);
			if(orbitIndex < 0) {
				display.render(ctx);
				continue;
			}
			net.minecraft.resources.Identifier icon = extrasIconFor(display);
			if(icon != null) {
				Vec3 iconPos = extrasOrbitPosition(display, orbitCenter, now, orbitIndex, orbitCount);
				ExtrasIconRenderer.renderIcon(ctx, icon, iconPos, iconSize, extrasOrbitTint(display, orbitIndex));
			}
			else {
				display.render(ctx);
			}
		}
		
		// White outline around the active, hovered and pointer-captured window
		WLCToplevel active = bridge.isActive() ? bridge.getMostRecentFocus() : null;
		WindowDisplay hovered = hoveredDisplay != null ? hoveredDisplay.target : null;
		WindowDisplay captured = pointerCapture != null ? pointerCapture.display : null;
		
		for(WindowDisplay display : displays) {
			if(orbit && display.following) continue;
			if(!(display.window instanceof WLCToplevel toplevel)) continue;
			if(toplevel != active && display != hovered && display != captured) continue;
			
			display.renderOutline(ctx, 0xFFFFFFFF, 1.0f);
		}
		
		extrasRenderTracers(ctx);
	}

	@Overwrite
	// called in the pick() method of MinecraftMixin
	public void updatePointer() {
		extrasEnsureState();
		if(bridge == null) return;
		
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		processPointerMotion(camera);
		
		ItemStack useItem;
		if((useItem = getPlayerUseWindowItem()) != null) {
			WLCToplevel toplevel = getToplevel(useItem);
			
			if(toplevel != null && toplevel.isAlive()) {
				WindowDisplay display = getOrCreateDisplay(toplevel);
				if(!playerWasUsingWindowItem) {
					display.anchorDistance = 2.0;
				}
				
				display.doGrabMove(camera.position(), new Vec3(camera.forwardVector()), new Vec3(camera.upVector()), camera.yRot());
				display.resolveIntoFreeSpace(true);
				lastItemDisplay = display;
				
				WaylandCraft.instance.bridge.focusSurface(toplevel);
			}
		}
		else if(playerWasUsingWindowItem && lastItemDisplay != null) {
			lastItemDisplay.liftOutOfBlocks();
			lastItemDisplay = null;
		}
		playerWasUsingWindowItem = useItem != null;
	}

	@Overwrite
	public void updateWorld(LevelExtractionContext ctx) {
		extrasEnsureState();
		for(WLCPopup popup : bridge.getMappedPopups()) {
			WLCAbstractWindow root = popup;
			while((root = ((WLCPopup) root).getParent()) instanceof WLCPopup);
			
			WLCToplevel toplevel = (WLCToplevel) root;
			boolean toplevelHasWindow = hasDisplayFor(toplevel);
			boolean popupHasWindow = hasDisplayFor(popup);
			if(toplevelHasWindow && !popupHasWindow) {
				getOrCreateDisplay(popup);
			}
			else if(!toplevelHasWindow && popupHasWindow) {
				displays.removeIf((w) -> w.window == popup);
			}
		}
		
		for(int i = displays.size() - 1; i >= 0; i--) {
			WindowDisplay display = displays.get(i);
			boolean valid = false;
			try {
				valid = display.isValid();
			}
			catch(RuntimeException ignored) {}
			if(valid) continue;
			 displays.remove(i);
			// A closed window must not remember its size or place at all
			boolean alive = false;
			try {
				alive = display.window.isAlive();
			}
			catch(RuntimeException ignored) {}
			extrasDistanceTargets.remove(display);
			extrasZoomTargets.remove(display);
			extrasTracers.remove(display);
			extrasOrbitPositions.remove(display);
			if(!alive) {
				String closedAppId = extrasAppId(display);
				if(closedAppId != null) extrasForgetLayout(closedAppId);
			}
		}
		displays.forEach((d) -> d.updateGeometry());
		
		for(WLCPopup popup : bridge.getMappedPopups()) {
			anchorToParent(popup);
		}
		
		// Billboard orientation and follow physics
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0L ? 0.0f : (float) ((now - lastFrameNanos) / 1.0e9d);
		lastFrameNanos = now;
		dt = Math.clamp(dt, 0.0f, 0.1f);
		
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		renumberFollowSlots();
		for(WindowDisplay display : displays) {
			if(!(display.window instanceof WLCToplevel)) continue;
			if(!display.isValid()) continue;
			
			extrasTickDistanceAnimation(display);
			extrasTickZoomAnimation(display);
			extrasRecordTracer(display);
			
			// While the player is pointing at the window, keep its orientation still for a moment
			// so that corners and edges can be clicked reliably
			boolean hovered = hoveredDisplay != null && hoveredDisplay.target == display;
			boolean debugScreenOpen = Minecraft.getInstance().getDebugOverlay().showDebugScreen();
			boolean freezeAllowed = !display.following && !debugScreenOpen
					&& !Minecraft.getInstance().options.getCameraType().isFirstPerson();
			if(hovered && freezeAllowed) display.holdOrientation(1000L);
			
			boolean carried = pointerGrabs.activeExclusiveGrab() instanceof CarryGrab carry && carry.window == display;
			
			if(display.following && !carried) {
				display.tickFollow(camera, Minecraft.getInstance().level, dt);
			}
			else {
				// Do not resize the window just because it was grabbed
				if(!carried && !display.manualDragging) display.followScale = 1.0f;
				if(display.billboard && display.attachState == AttachState.FREE && display.orientationAllowed()) {
					display.orientToCamera(camera, dt);
				}
			}
		}
	}

	@Overwrite
	public void onClientTick(Minecraft minecraft) {
		extrasEnsureState();
		ExtrasOptions.refresh();
		extrasTickCameraLayout();
		extrasTickBowCloses();
		updateHoverFocus(minecraft.gameRenderer.getMainCamera());
		if(minecraft.player == null) return;
		if(bridge == null || !bridge.isActive()) return;
		checkKeybinds(minecraft);
		
		// Dropping a carried window: the "drag" key was released
		if(pointerGrabs.activeExclusiveGrab() instanceof CarryGrab && !keyDragWindow.isDown()) {
			pointerGrabs.releaseAll();
		}
		
		WLCToplevel[] newToplevels = bridge.getNewToplevels();
		itemManager.giveItemsIfMissing(newToplevels);
		autoPlaceToplevels(newToplevels);
		
		boolean inWMScreen = Minecraft.getInstance().screen instanceof WindowManagerScreen;
		
		// Make sure the toplevels are focused in their respective order and being refocused when a toplevel disappears
		if(!inWMScreen) {
			WLCToplevel focus = bridge.getMostToLeastRecentFocus()
					.filter((t) -> hasDisplayFor(t))
					.findFirst()
					.orElse(null);
			
			bridge.focusSurface(focus);
		}
		
		updateOutputSize(inWMScreen);
		
		// Leaving capture mode when there is nothing left to type into
		if(keyboardCaptureMode != KeyboardCaptureMode.NONE) {
			WLCToplevel captureTarget = bridge.getMostRecentFocus();
			boolean hasWindows = bridge.getMappedToplevels().length > 0;
			if(!hasWindows || captureTarget == null || !captureTarget.isAlive()) {
				disableKeyboardCapture();
			}
		}
	}

	@Overwrite
	private void checkKeybinds(Minecraft minecraft) {
		if(keyMoveWindow3rd.consumeClick() && Minecraft.getInstance().screen == null) {
			CameraType cameraType = Minecraft.getInstance().options.getCameraType();
			if(cameraType != CameraType.FIRST_PERSON) {
				// The editor positions the window by hand, so drop pending animations
				extrasZoomTargets.clear();
				extrasDistanceTargets.clear();
				Minecraft.getInstance().setScreen(new WindowDragScreen(extrasSelf()));
			}
			else if(Minecraft.getInstance().player != null) {
				Minecraft.getInstance().gui.getChat().addClientSystemMessage(Component.translatable("waylandcraft.chat.third_person_only"));
			}
			return;
		}
		
		if(keyOpenScreen.consumeClick()) {
			disableKeyboardCapture();
			pointerGrabs.releaseAll();
			minecraft.setScreen(new WindowManagerScreen(WaylandCraft.instance));
		}
		else if(keyOpenAppLauncher.consumeClick()) {
			minecraft.setScreen(new AppLauncherScreen(WaylandCraft.instance));
		}
		else if(keyCaptureKeyboard.consumeClick()) {
			enableKeyboardCapture(false);
		}
		else if(keyFollowWindow.consumeClick()) {
			toggleFollow();
		}
	}

	@Unique
	/* Toggle follow mode for the hovered window, or clear all followed windows
	 * when nothing is hovered
	 */
	private void toggleFollow() {
		if(keyboardCaptureMode != KeyboardCaptureMode.NONE) return;
		
		WindowDisplay display = hoveredDisplay != null ? hoveredDisplay.target : null;
		if(display != null && displays.contains(display) && display.isValid()) {
			display.following = !display.following;
			display.followVelocity = Vec3.ZERO;
			if(display.following) {
				display.billboard = true;
				display.startFollowing();
			}
			
			return;
		}
		
		for(WindowDisplay d : displays) {
			if(d.following) {
				d.following = false;
				d.followVelocity = Vec3.ZERO;
			}
		}
	}

	@Unique
	private com.google.gson.JsonObject windowLayoutCache = null;

	@Unique
	private String windowLayoutCacheJson = null;

	@Unique
	private long extrasLayoutFlushAt = 0L;

	@Unique
	private boolean extrasLayoutDirty = false;

	@Unique
	private CameraType extrasLastCameraType = null;

	@Unique
	private static final String[] EXTRA_LAYOUT_PROFILES = new String[] { "1", "2", "3" };

	@Unique
	/* Camera profile names: 1 = first person, 2 = third person front, 3 = third person back */
	private static String extrasLayoutProfile(CameraType type) {
		if(type == CameraType.THIRD_PERSON_BACK) return "3";
		if(type == CameraType.THIRD_PERSON_FRONT) return "2";
		return "1";
	}

	@Unique
	private static String extrasCurrentProfile() {
		return extrasLayoutProfile(Minecraft.getInstance().options.getCameraType());
	}

	@Unique
	private com.google.gson.JsonObject windowLayoutObject() {
		if(extrasLayoutDirty && windowLayoutCache != null) return windowLayoutCache;
		String json = settings.getWindowLayout();
		if(json == null) json = "{}";
		if(!json.equals(windowLayoutCacheJson) || windowLayoutCache == null) {
			windowLayoutCacheJson = json;
			try {
				windowLayoutCache = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
			}
			catch(Exception e) {
				windowLayoutCache = new com.google.gson.JsonObject();
			}
		}
		return windowLayoutCache;
	}

	@Unique
	private void extrasStoreLayout(com.google.gson.JsonObject object) {
		windowLayoutCache = object;
		windowLayoutCacheJson = object.toString();
		extrasLayoutDirty = true;
	}

	@Unique
	/* Writing settings.json on every wheel tick would thrash the disk, so writes are throttled */
	private void extrasFlushLayout(boolean force) {
		long now = System.currentTimeMillis();
		if(!extrasLayoutDirty && !force) return;
		if(!force && now - extrasLayoutFlushAt < 1500L) return;
		extrasLayoutFlushAt = now;
		extrasLayoutDirty = false;
		if(settingsManager == null) return;
		String json = windowLayoutCache == null ? "{}" : windowLayoutCache.toString();
		windowLayoutCacheJson = json;
		settingsManager.setTextSetting(ExtrasSettings.WINDOW_LAYOUT, json);
	}

	@Unique
	/* Every window that gets closed forgets its size and place completely */
	private void extrasForgetLayout(String appId) {
		if(appId == null || appId.isEmpty()) return;
		com.google.gson.JsonObject object = windowLayoutObject();
		if(!object.has(appId)) return;
		object.remove(appId);
		extrasLayoutDirty = true;
		extrasFlushLayout(true);
	}

	@Unique
	private boolean extrasLayoutResetOnce = false;

	@Unique
	/* Old layouts would make a freshly opened window appear where it was left in a
	 * previous session, so they are dropped once on world join.
	 */
	private void extrasResetWindowLayoutOnce() {
		if(extrasLayoutResetOnce) return;
		extrasLayoutResetOnce = true;
		windowLayoutCache = new com.google.gson.JsonObject();
		windowLayoutCacheJson = "{}";
		extrasLayoutDirty = true;
		extrasFlushLayout(true);
	}

	@Unique
	private static @Nullable double[] extrasReadPlacement(com.google.gson.JsonArray array) {
		if(array == null || array.size() < 4) return null;
		int count = Math.min(5, array.size());
		double[] values = new double[count];
		for(int i = 0; i < count; i++) {
			values[i] = array.get(i).getAsDouble();
		}
		return values;
	}

	@Unique
	private static @Nullable String extrasAppId(WindowDisplay display) {
		if(display == null || !(display.window instanceof WLCToplevel toplevel)) return null;
		String appId = toplevel.appID;
		if(appId == null || appId.isEmpty()) return null;
		return appId;
	}

	@Unique
	/* Saved placement of an application window in the given camera profile, relative to the player */
	public @Nullable double[] getWindowPlacementFor(String profile, String appId) {
		if(appId == null || appId.isEmpty()) return null;
		com.google.gson.JsonObject object = windowLayoutObject();
		if(!object.has(appId)) return null;
		com.google.gson.JsonElement entry = object.get(appId);
		if(entry.isJsonObject()) {
			com.google.gson.JsonObject profiles = entry.getAsJsonObject();
			if(profiles.has(profile) && profiles.get(profile).isJsonArray()) {
				return extrasReadPlacement(profiles.getAsJsonArray(profile));
			}
			return null;
		}
		if(entry.isJsonArray()) {
			// Layouts saved before the split were shared by all camera modes
			return extrasReadPlacement(entry.getAsJsonArray());
		}
		return null;
	}

	@Unique
	/* Saved placement of an application window for the camera mode that is active right now */
	public @Nullable double[] getWindowPlacement(String appId) {
		return getWindowPlacementFor(extrasCurrentProfile(), appId);
	}

	@Unique
	/* Any saved placement, used to restore a window the first time it shows up */
	public @Nullable double[] getWindowPlacementAny(String appId) {
		if(appId == null || appId.isEmpty()) return null;
		com.google.gson.JsonObject object = windowLayoutObject();
		if(!object.has(appId)) return null;
		com.google.gson.JsonElement entry = object.get(appId);
		if(entry.isJsonArray()) return extrasReadPlacement(entry.getAsJsonArray());
		if(entry.isJsonObject()) {
			com.google.gson.JsonObject profiles = entry.getAsJsonObject();
			for(String key : EXTRA_LAYOUT_PROFILES) {
				if(profiles.has(key) && profiles.get(key).isJsonArray()) return extrasReadPlacement(profiles.getAsJsonArray(key));
			}
		}
		return null;
	}

	@Unique
	public void saveWindowPlacementFor(String profile, String appId, Vec3 offset, float zoom, float thirdScale) {
		if(appId == null || appId.isEmpty() || Minecraft.getInstance().player == null) return;
		
		com.google.gson.JsonObject object = windowLayoutObject().deepCopy();
		com.google.gson.JsonObject entry = new com.google.gson.JsonObject();
		if(object.has(appId)) {
			com.google.gson.JsonElement old = object.get(appId);
			if(old.isJsonObject()) {
				entry = old.getAsJsonObject().deepCopy();
			}
			else if(old.isJsonArray()) {
				// migrate the old shared layout into every camera profile once
				for(String key : EXTRA_LAYOUT_PROFILES) entry.add(key, old.deepCopy());
			}
		}
		
		com.google.gson.JsonArray array = new com.google.gson.JsonArray();
		array.add(Math.round(offset.x * 100.0) / 100.0);
		array.add(Math.round(offset.y * 100.0) / 100.0);
		array.add(Math.round(offset.z * 100.0) / 100.0);
		array.add(Math.round(zoom * 100.0) / 100.0);
		array.add(Math.round(thirdScale * 100.0) / 100.0);
		entry.add(profile, array);
		object.add(appId, entry);
		
		extrasStoreLayout(object);
		extrasFlushLayout(false);
	}

	@Unique
	public void saveWindowPlacement(String appId, Vec3 offset, float zoom, float thirdScale) {
		saveWindowPlacementFor(extrasCurrentProfile(), appId, offset, zoom, thirdScale);
	}

	@Unique
	public void saveCurrentPlacementFor(String profile, WindowDisplay display) {
		if(Minecraft.getInstance().player == null) return;
		String appId = extrasAppId(display);
		if(appId == null) return;
		
		Vec3 offset = display.pivot.subtract(Minecraft.getInstance().player.position());
		saveWindowPlacementFor(profile, appId, offset, display.zoom, display.thirdScale);
	}

	@Unique
	public void saveCurrentPlacement(WindowDisplay display) {
		saveCurrentPlacementFor(extrasCurrentProfile(), display);
	}

	@Unique
	/* Applies the stored layout of one camera profile to all windows */
	private void extrasApplyLayout(String profile) {
		Minecraft minecraft = Minecraft.getInstance();
		if(minecraft.player == null) return;
		
		Vec3 playerPos = minecraft.player.position();
		double yaw = Math.toRadians(minecraft.player.getYRot());
		Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		
		for(WindowDisplay display : displays) {
			String appId = extrasAppId(display);
			if(appId == null) continue;
			double[] saved = getWindowPlacementFor(profile, appId);
			if(saved == null) continue;
			
			display.pivot = playerPos.add(saved[0], saved[1], saved[2]);
			extrasZoomTargets.remove(display);
			display.zoom = (float) saved[3];
			if(saved.length >= 5) display.thirdScale = (float) saved[4];
			display.updateGeometry();
			
			Vec3 delta = display.pivot.subtract(playerPos);
			display.followManualOffset = new Vec3(delta.dot(rightBody), delta.y, delta.dot(forwardBody));
			if(display.following) display.refreshFollowAnchorFromCurrent();
		}
	}

	@Unique
	/* Forgets the remembered window size in every camera profile and falls back to
	 * the size that was stored for the first person view.
	 */
	@Override
	public void extrasResetSizeToFirstPerson(WindowDisplay display) {
		String appId = extrasAppId(display);
		if(appId == null || Minecraft.getInstance().player == null) return;
		com.google.gson.JsonObject object = windowLayoutObject().deepCopy();
		if(!object.has(appId)) return;
		com.google.gson.JsonElement entryElement = object.get(appId);
		if(!entryElement.isJsonObject()) return;

		com.google.gson.JsonObject profiles = entryElement.getAsJsonObject();
		double[] first = null;
		if(profiles.has("1") && profiles.get("1").isJsonArray()) first = extrasReadPlacement(profiles.getAsJsonArray("1"));
		if(first == null) first = getWindowPlacementAny(appId);
		if(first == null) return;

		double firstZoom = first[3];
		double firstScale = first.length >= 5 ? first[4] : 1.0;
		String[] layoutProfiles = EXTRA_LAYOUT_PROFILES;
		if(layoutProfiles == null) layoutProfiles = new String[] { "1", "2", "3" };
		for(String key : layoutProfiles) {
			if(!profiles.has(key) || !profiles.get(key).isJsonArray()) continue;
			com.google.gson.JsonArray array = profiles.getAsJsonArray(key).deepCopy();
			while(array.size() < 5) array.add(1.0);
			array.set(3, new com.google.gson.JsonPrimitive(Math.round(firstZoom * 100.0) / 100.0));
			array.set(4, new com.google.gson.JsonPrimitive(Math.round(firstScale * 100.0) / 100.0));
			profiles.add(key, array);
		}

		object.add(appId, profiles);
		extrasStoreLayout(object);
		extrasFlushLayout(true);

		display.zoom = (float) firstZoom;
		display.thirdScale = (float) firstScale;
	}

	@Unique
	private long extrasSizeFeedbackUntil = 0L;

	@Unique
	private int extrasSizeFeedbackDir = 0;

	@Unique
	private long extrasDistanceFeedbackUntil = 0L;

	@Unique
	private int extrasDistanceFeedbackDir = 0;

	@Unique
	/* The window whose distance is currently shown in the HUD. The HUD shows the stored
	 * anchor distance instead of the live player distance, so walking around does not
	 * make the number jump.
	 */
	private WindowDisplay extrasDistanceTracked = null;

	@Unique
	/* Called when the HUD starts showing a window: pick up its current distance once. */
	public void extrasTrackDisplayDistance(WindowDisplay display) {
		if(display == extrasDistanceTracked) return;
		extrasDistanceTracked = display;
		if(display == null || Minecraft.getInstance().player == null) return;
		double actual = display.pivot.distanceTo(Minecraft.getInstance().player.position().add(0, 1.2, 0));
		display.anchorDistance = Math.clamp(actual, 0.5d, 20.0d);
	}

	@Unique
	/* Moves a window away from or towards the player and keeps the remembered distance in
	 * sync. While carrying, the carry grab owns the window position, so only the anchor
	 * distance is changed there. Returns +1 when it moved away, -1 when it came closer.
	 */
	private int extrasChangeDistance(WindowDisplay display, double scrollY) {
		Minecraft minecraft = Minecraft.getInstance();
		if(display == null || minecraft.player == null) return 0;
		Vec3 playerPos = minecraft.player.position().add(0, 1.2, 0);
		double step = scrollY * 0.5;
		extrasDistanceTracked = display;

		if(pointerGrabs.activeExclusiveGrab() instanceof CarryGrab carry && carry.window == display) {
			// The carry grab positions the window every frame from anchorDistance
			display.anchorDistance = Math.clamp(display.anchorDistance + step, 0.5d, 20.0d);
			return step >= 0 ? 1 : -1;
		}

		double target = Math.clamp(display.anchorDistance + step, 0.5d, 20.0d);
		Vec3 dir = display.pivot.subtract(playerPos);
		if(dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, 0, 1);
		Vec3 targetPos = playerPos.add(dir.normalize().scale(target));
		if(ExtrasOptions.smoothWindowAnimation && !display.following) {
			// Smooth slide to the new distance instead of jumping there
			extrasDistanceTargets.put(display, targetPos);
		}
		else {
			display.pivot = targetPos;
			display.updateGeometry();
		}
		display.anchorDistance = target;

		if(display.following) {
			// Followed windows are pulled back by the follow spring, so move its anchor
			// together with the window. First person follows followOffsetWorld, third
			// person follows followManualOffset, so both are refreshed here.
			display.refreshFollowAnchorFromCurrent();
			Vec3 delta = display.pivot.subtract(Minecraft.getInstance().player.position());
			double yaw = Math.toRadians(Minecraft.getInstance().player.getYRot());
			Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
			Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			display.followManualOffset = new Vec3(delta.dot(rightBody), delta.y, delta.dot(forwardBody));
		}
		return step >= 0 ? 1 : -1;
	}

	@Unique
	private void extrasPulseSize(double scrollY) {
		extrasSizeFeedbackUntil = System.currentTimeMillis() + 1200L;
		extrasSizeFeedbackDir = scrollY > 0 ? -1 : 1;
	}

	@Unique
	private void extrasPulseDistance(int direction) {
		extrasDistanceFeedbackUntil = System.currentTimeMillis() + 1200L;
		extrasDistanceFeedbackDir = direction;
	}

	@Unique
	private static void extrasHudLine(GuiGraphicsExtractor context, Font font, int x, int y, String text, int color) {
		context.text(font, text, x, y, color, true);
	}

	@Unique
	/* Overlay for the X (carry window) mode: lists the key combinations and shows
	 * colour coded feedback when the window changes size or distance.
	 */
	private void extrasRenderCarryHud(GuiGraphicsExtractor context, DeltaTracker deltaTracker) {
		Minecraft minecraft = Minecraft.getInstance();
		if(minecraft.screen != null || minecraft.player == null) return;

		CarryGrab grab = pointerGrabs.activeExclusiveGrab() instanceof CarryGrab carried ? carried : null;
		boolean carrying = grab != null && grab.window != null;
		if(!carrying && !keyDragWindow.isDown()) return;

		WindowDisplay display = carrying ? grab.window : (hoveredDisplay == null ? null : hoveredDisplay.target);
		Font font = minecraft.font;
		int x = 10;
		int y = context.guiHeight() - 132;
		int step = font.lineHeight + 2;

		int gray = 0xFF9E9E9E;
		int white = 0xFFE8E8E8;
		int green = 0xFF55FF55;
		int red = 0xFFFF5A5A;
		int cyan = 0xFF55D8FF;
		int orange = 0xFFFFAA33;

		extrasTrackDisplayDistance(display);

		extrasHudLine(context, font, x, y, ExtrasLang.tr("X + LMB: pick up / drag a window", "X + ЛКМ — взять и перетащить окно"), white);
		y += step;
		extrasHudLine(context, font, x, y, ExtrasLang.tr("LMB: rotate the window while carried", "ЛКМ — вращать окно (пока несёшь)"), gray);
		y += step;
		extrasHudLine(context, font, x, y, ExtrasLang.tr("Wheel: window size", "колесо — размер окна"), gray);
		y += step;
		extrasHudLine(context, font, x, y, ExtrasLang.tr("Alt + wheel: size of the aimed window", "Alt + колесо — размер окна под прицелом"), gray);
		y += step;
		extrasHudLine(context, font, x, y, ExtrasLang.tr("Ctrl + wheel: window distance", "Ctrl + колесо — дистанция окна"), gray);
		y += step;
		extrasHudLine(context, font, x, y, ExtrasLang.tr("R: follow on/off, M: editor (3rd person)", "R — вкл/выкл следование, M — редактор (3-е лицо)"), gray);
		y += step;

		long now = System.currentTimeMillis();
		int sizeColor = now < extrasSizeFeedbackUntil ? (extrasSizeFeedbackDir > 0 ? green : red) : white;
		String size = display == null
				? ExtrasLang.tr("aim at a window to change its size", "наведись на окно, чтобы менять размер")
				: String.format(ExtrasLang.tr("size x%.2f", "размер x%.2f"), display.zoom);
		String sizeDir = now < extrasSizeFeedbackUntil
				? (extrasSizeFeedbackDir > 0 ? ExtrasLang.tr("  BIGGER", "  БОЛЬШЕ") : ExtrasLang.tr("  SMALLER", "  МЕНЬШЕ"))
				: "";
		extrasHudLine(context, font, x, y, size + sizeDir, sizeColor);
		y += step;

		int distanceColor = now < extrasDistanceFeedbackUntil ? (extrasDistanceFeedbackDir > 0 ? orange : cyan) : white;
		String distance = display == null ? "" : String.format(ExtrasLang.tr("distance %.2f", "дистанция %.2f"), display.anchorDistance);
		String distanceDir = now < extrasDistanceFeedbackUntil
				? (extrasDistanceFeedbackDir > 0 ? ExtrasLang.tr("  FURTHER", "  ДАЛЬШЕ") : ExtrasLang.tr("  CLOSER", "  БЛИЖЕ"))
				: "";
		extrasHudLine(context, font, x, y, distance + distanceDir, distanceColor);
	}

	@Unique
	/* Every camera mode keeps its own window layout: save the old one, load the new one */
	private void extrasTickCameraLayout() {
		Minecraft minecraft = Minecraft.getInstance();
		if(minecraft.player == null) return;
		CameraType type = minecraft.options.getCameraType();
		if(extrasLastCameraType == null) {
			extrasLastCameraType = type;
			return;
		}
		if(type == extrasLastCameraType) {
			extrasFlushLayout(false);
			return;
		}
		
		// Remember exactly how the windows look in the camera mode we are leaving, so
		// coming back restores that view instead of an old saved spot.
		String oldProfile = extrasLayoutProfile(extrasLastCameraType);
		for(WindowDisplay display : displays) {
			String appId = extrasAppId(display);
			if(appId != null) {
				saveCurrentPlacementFor(oldProfile, display);
			}
		}
		
		// If the new mode has no layout for a window yet, remember the current one,
		// otherwise the window would inherit the size of the other camera mode.
		String newProfile = extrasLayoutProfile(type);
		for(WindowDisplay display : displays) {
			String appId = extrasAppId(display);
			if(appId != null && getWindowPlacementFor(newProfile, appId) == null) {
				saveCurrentPlacementFor(newProfile, display);
			}
		}

		extrasLastCameraType = type;
		extrasTracers.clear();
		extrasDistanceTargets.clear();
		extrasZoomTargets.clear();
		extrasApplyLayout(newProfile);
		extrasFlushLayout(true);
	}

	@Unique
	/* Favourite and recently launched applications */
	public String[] getFavoriteApps() {
		return parseAppList(settings.getFavoriteApps());
	}

	@Unique
	public String[] getRecentApps() {
		return parseAppList(settings.getRecentApps());
	}

	@Unique
	public boolean isFavorite(String appId) {
		for(String id : getFavoriteApps()) {
			if(id.equals(appId)) return true;
		}
		return false;
	}

	@Unique
	public void toggleFavorite(String appId) {
		if(appId == null) return;
		java.util.List<String> favorites = new java.util.ArrayList<>(java.util.Arrays.asList(getFavoriteApps()));
		if(favorites.contains(appId)) favorites.remove(appId);
		else favorites.add(0, appId);
		if(favorites.size() > 32) favorites = favorites.subList(0, 32);
		settingsManager.setTextSetting(WaylandCraftSettings.FAVORITE_APPS, toJsonArray(favorites));
	}

	@Unique
	public void recordRecentApp(String appId) {
		if(appId == null) return;
		java.util.List<String> recent = new java.util.ArrayList<>(java.util.Arrays.asList(getRecentApps()));
		recent.remove(appId);
		recent.add(0, appId);
		if(recent.size() > 12) recent = recent.subList(0, 12);
		settingsManager.setTextSetting(WaylandCraftSettings.RECENT_APPS, toJsonArray(recent));
	}

	@Unique
	private static String[] parseAppList(String json) {
		if(json == null || json.isEmpty()) return new String[0];
		try {
			String[] parsed = new com.google.gson.Gson().fromJson(json, String[].class);
			return parsed != null ? parsed : new String[0];
		}
		catch(Exception e) {
			return new String[0];
		}
	}

	@Unique
	private static String toJsonArray(java.util.List<String> values) {
		com.google.gson.JsonArray array = new com.google.gson.JsonArray();
		for(String value : values) array.add(value);
		return array.toString();
	}

	@Unique
	/* Terminate the application that owns the given window */
	public void killToplevel(@Nullable WLCToplevel toplevel) {
		if(toplevel == null || bridge == null || !bridge.isActive()) return;
		
		int pid = bridge.getToplevelClientPid(toplevel);
		if(pid <= 0) return;
		
		Optional<ProcessHandle> handle = ProcessHandle.of(pid);
		if(handle.isEmpty()) return;
		ProcessHandle proc = handle.get();
		
		proc.destroy();
		Thread killer = new Thread(() -> {
			try {
				Thread.sleep(1500L);
			} catch (InterruptedException e) {
				return;
			}
			if(proc.isAlive()) proc.destroyForcibly();
		}, "waylandcraft-kill-" + pid);
		killer.setDaemon(true);
		killer.start();
	}

	@Unique
	/* Bring a window to the front of the rendering order */
	/* Focus a window after the player has been looking at it for a second.
	 * The range is much larger than the interaction range, so distant windows can
	 * be activated just by looking at them.
	 */
	private void updateHoverFocus(Camera camera) {
		if(settings == null || !settings.getFocusOnHover() || bridge == null || !bridge.isActive()) {
			resetHoverFocus();
			return;
		}
		if(Minecraft.getInstance().screen != null || Minecraft.getInstance().level == null) {
			resetHoverFocus();
			return;
		}
		
		Vec3 pos = camera.position();
		Vec3 look = new Vec3(camera.forwardVector()).normalize();
		WindowDisplay best = null;
		double bestDistance = 24.0;
		
		for(WindowDisplay display : new ArrayList<>(displays)) {
			DisplayHitResult hit;
			try {
				if(!display.isValid()) continue;
				hit = display.intersect(pos, look);
			}
			catch(RuntimeException e) {
				// The native surface can disappear between frames: skip it instead of crashing
				continue;
			}
			if(hit == null || hit.isMiss()) continue;
			double distance = hit.position.distanceTo(pos);
			if(distance < bestDistance) {
				bestDistance = distance;
				best = display;
			}
		}
		
		if(best == null) {
			resetHoverFocus();
			return;
		}
		
		long now = System.currentTimeMillis();
		if(hoverFocusCandidate != best) {
			hoverFocusCandidate = best;
			hoverFocusSince = now;
			hoverFocusApplied = false;
			return;
		}
		
		if(!hoverFocusApplied && now - hoverFocusSince >= 1000L) {
			hoverFocusApplied = true;
			if(best.window instanceof WLCToplevel toplevel) {
				raiseDisplay(best);
				bridge.focusSurface(toplevel);
			}
		}
	}

	@Unique
	private void resetHoverFocus() {
		hoverFocusCandidate = null;
		hoverFocusSince = 0L;
		hoverFocusApplied = false;
	}

	@Unique
	public void raiseDisplay(WindowDisplay display) {
		if(display == null) return;
		if(displays.remove(display)) {
			displays.add(display);
		}
	}

	@Unique
	/* Hide the given window (minimize) */
	public void minimizeToplevel(@Nullable WLCToplevel toplevel) {
		if(toplevel == null) return;
		displays.removeIf((display) -> display.window == toplevel);
	}

	@Overwrite
	private void onClientJoin(ClientPacketListener listener, PacketSender sender, Minecraft minecraft) {
		extrasResetWindowLayoutOnce();
		minecraft.getChatListener().handleSystemMessage(Component.translatable("waylandcraft.chat.compositor_running", waylandSocket), false);
		if(x11Display != null) minecraft.getChatListener().handleSystemMessage(Component.translatable("waylandcraft.chat.xwayland_running", x11Display), false);
		itemManager.giveItemsIfMissing(bridge.getMappedToplevels());
	}

	@Unique
	/* Newly opened app windows are placed in front of the player, so launching an app
	 * from the in-game app launcher shows up as a window right away.
	 */
	private void renumberFollowSlots() {
		int slot = 0;
		for(WindowDisplay display : displays) {
			if(display.following) display.followSlot = slot++;
		}
	}

	@Unique
	private void autoPlaceToplevels(WLCToplevel[] toplevels) {
		if(toplevels.length == 0) return;
		if(Minecraft.getInstance().level == null) return;
		
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vec3 pos = camera.position();
		Vec3 look = new Vec3(camera.forwardVector()).normalize();
		Vec3 up = new Vec3(camera.upVector()).normalize();
		
		for(WLCToplevel toplevel : toplevels) {
			if(toplevel == null || hasDisplayFor(toplevel)) continue;
			
			WindowDisplay display = getOrCreateDisplay(toplevel);
			display.anchorDistance = 2.5;
			
			String appId = toplevel instanceof WLCToplevel t ? t.appID : null;
			double[] saved = getWindowPlacement(appId);
			if(saved == null) saved = getWindowPlacementAny(appId);
			if(saved != null && Minecraft.getInstance().player != null) {
				// Restore the place where the window was left last time
				display.pivot = Minecraft.getInstance().player.position().add(saved[0], saved[1], saved[2]);
				display.zoom = (float) saved[3];
				if(saved.length >= 5) {
					display.thirdScale = (float) saved[4];
				}
				display.rotate(look.reverse(), up.reverse());
				display.resolveIntoFreeSpace(true);
				
				// Follow mode should keep extrasSelf() restored spot as well
				Vec3 delta = display.pivot.subtract(Minecraft.getInstance().player.position());
				double yaw = Math.toRadians(Minecraft.getInstance().player.getYRot());
				Vec3 rightBody = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
				Vec3 forwardBody = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
				display.followManualOffset = new Vec3(delta.dot(rightBody), delta.y, delta.dot(forwardBody));
			}
			else {
				// New windows always appear right in front of the player's face
				LocalPlayer player = Minecraft.getInstance().player;
				Vec3 eye = player.getEyePosition();
				Vec3 view = player.getViewVector(1.0f).normalize();
				display.pivot = eye.add(view.scale(2.5));
				display.rotate(view.reverse(), up.reverse());
				display.resolveIntoFreeSpace(true);
				display.followManualOffset = null;
			}
			saveCurrentPlacement(display);
		}
	}

	@Overwrite
	public WindowDisplay getOrCreateDisplay(WLCAbstractWindow window) {
		WindowDisplay display = getDisplay(window);
		if(display != null) return display;
		
		display = new WindowDisplay(window);
		display.billboard = settings.getFaceMeByDefault();
		displays.add(display);
		
		return display;
	}

	@Overwrite
	private void processPointerMotion(Camera camera) {
		if(bridge == null || !bridge.isActive()) return;
		this.cursorShape = null;
		
		if(pointerCapture != null) {
			if(!pointerCapture.isValid()) {
				disablePointerCapture();
				return;
			}
			
			if(pointerCapture instanceof LockedPointerCapture) this.cursorShape = bridge.getCursorShape();
			else this.cursorShape = CursorShape.HIDE;
			
			boolean locked = pointerCapture.surface != null && pointerCapture.surface.isAlive() && bridge.maybeLockPointer(pointerCapture.surface);
			boolean detach = settings.getDetachCursor();
			if(pointerCapture instanceof LockedPointerCapture && !locked) {
				PointerCapture old = pointerCapture;
				disablePointerCapture();
				if(detach) {
					pointerCapture = ((WaylandCraft)(Object)this).new MotionPointerCapture(old.display, old.pressedButtons);
				}
			}
			else if(pointerCapture instanceof MotionPointerCapture && locked) {
				PointerCapture old = pointerCapture;
				disablePointerCapture();
				if(detach) {
					pointerCapture = ((WaylandCraft)(Object)this).new LockedPointerCapture(old.display, old.surface, old.pressedButtons);
				}
			}
			
			return;
		}
		
		// Reset hovered display and pick block override
		this.hoveredDisplay = null;
		this.overridePickBlock = false;
		
		if(Minecraft.getInstance().screen instanceof WindowManagerScreen) {
			return;
		}
		else if(Minecraft.getInstance().screen != null) {
			pointerGrabs.releaseAll();
			bridge.sendMotionOutside();
			return;
		}
		
		Vec3 pos = camera.position();
		Vec3 look = new Vec3(camera.forwardVector());
		Vec3 up = new Vec3(camera.upVector());
		
		DisplayHitResult finalHitResult = null;
		double finalDistance = Double.POSITIVE_INFINITY;
		for(WindowDisplay display : new ArrayList<>(displays)) {
			DisplayHitResult hit;
			try {
				if(!display.isValid()) continue;
				hit = display.intersect(pos, look);
			}
			catch(RuntimeException e) {
				// The native surface can disappear between frames: skip it instead of crashing
				continue;
			}
			if(hit == null || hit.isMiss()) continue;
			
			double dist = hit.position.distanceToSqr(pos);
			if(finalHitResult == null || dist < finalDistance) {
				finalHitResult = hit;
				finalDistance = dist;
			}
		}
		
		// Check if game hit result closer
		// Must use trueGameHitResult because the game hit result is overridden by overridePickBlock
		HitResult gameHitResult = trueGameHitResult;
		double gameHitDistance = (gameHitResult == null || gameHitResult.getType() == HitResult.Type.MISS) ? Double.POSITIVE_INFINITY : gameHitResult.getLocation().distanceToSqr(pos);
		if(gameHitDistance < finalDistance) finalHitResult = null;
		
		// Check for player reach
		if(finalHitResult != null && !finalHitResult.position.closerThan(pos, Minecraft.getInstance().player.blockInteractionRange())) finalHitResult = null;
		
		if(!pointerGrabs.isExclusiveGrabActive()) hoveredDisplay = finalHitResult;
		
		// Check for pointer grab and short-circuit if any
		if(pointerGrabs.isGrabActive()) {
			this.overridePickBlock = true;
			this.cursorShape = bridge.getCursorShape();
			
			pointerGrabs.moveWorld(pos, look, up, camera.yRot(), camera.xRot());
			if(finalHitResult != null) {
				pointerGrabs.hover(finalHitResult.target.window, finalHitResult.surface, finalHitResult.surfaceLocalRelative.x, finalHitResult.surfaceLocalRelative.y);
			}
			else {
				pointerGrabs.hoverNone();
			}
			
			return;
		}
		
		/* All of the following code will only be executed when there aren't any active pointer grabs */
		
		if(hoveredDisplay != null && !canStartInteracting()) hoveredDisplay = null;
		
		if(hoveredDisplay != null) {
			this.overridePickBlock = true;
		}
		
		if(hoveredDisplay != null && hoveredDisplay.dist >= 0) {
			WindowDisplay display = hoveredDisplay.target;
			WLCSurface surface = hoveredDisplay.surface;
			Vec3 rel = hoveredDisplay.surfaceLocalRelative;
			
			this.cursorShape = bridge.getCursorShape();
			bridge.sendMotionRefocus(surface, rel.x, rel.y);
			
			if(keyboardCaptureMode != KeyboardCaptureMode.NONE) {
				boolean pointerLocked = bridge.maybeLockPointer(surface);
				if(pointerLocked) {
					pointerCapture = ((WaylandCraft)(Object)this).new LockedPointerCapture(display, surface);
				}
				else if(settings.getDetachCursor()) {
					pointerCapture = ((WaylandCraft)(Object)this).new MotionPointerCapture(display);
				}
			}
			

		}
		else {
			bridge.sendMotionOutside();
		}
	}

	@Overwrite
	/* Handle mouse button input
	 * Returns true when the mouse button action has been consumed
	 */
	public boolean onButtonPress(long windowHandle, int button, int action, int modifiers) {
		if(bridge == null || !bridge.isActive()) return false;
		
		if(pointerCapture != null) {
			if(action == 1 && !pointerCapture.pressedButtons.contains(button)) {
				bridge.sendButton(0x110 + button, 1);
				pointerCapture.pressedButtons.add(button);
			}
			else if(action == 0 && pointerCapture.pressedButtons.contains(button)) {
				bridge.sendButton(0x110 + button, 0);
				pointerCapture.pressedButtons.remove(button);
			}
			else if(action == 0) {
				// Forward release to minecraft if it wasn't part of extrasSelf() pointer capture
				return false;
			}
			return true;
		}
		
		// Hold the drag key and click a window to pick it up
		if(action == 1 && button == 0 && keyboardCaptureMode == KeyboardCaptureMode.NONE
				&& keyDragWindow.isDown() && !pointerGrabs.isExclusiveGrabActive()
				&& hoveredDisplay != null && hoveredDisplay.dist >= 0) {
			WindowDisplay display = hoveredDisplay.target;
			
			// Followed windows can be dragged only in first person, and they keep following
			boolean firstPerson = Minecraft.getInstance().options.getCameraType().isFirstPerson();
			if(!display.following || firstPerson) {
				hoveredDisplay = null;
				pointerGrabs.startExclusive(new CarryGrab(display));
				return true;
			}
		}
		
		if(action == 0 && pointerGrabs.isGrabActive(button)) {
			pointerGrabs.release(button);
			return true;
		}
		
		if(pointerGrabs.activeExclusiveGrab() instanceof CarryGrab carry && button == 0) {
			carry.setRotating(action == 1);
			return true;
		}
		
		if(pointerGrabs.isExclusiveGrabActive()) return true;
		
		// Handle implicit pointer grab button presses
		if(action == 1) {
			// Start new implicit grab when conditions are met
			if(!pointerGrabs.isImplicitActive() && hoveredDisplay != null && hoveredDisplay.dist >= 0) {
				pointerGrabs.startImplicit(hoveredDisplay);
				WLCAbstractWindow window = hoveredDisplay.target.window;
				if(window instanceof WLCToplevel) bridge.focusSurface((WLCToplevel) window);
			}
			
			// If an implicit pointer grab is now active, capture the button press
			if(pointerGrabs.isImplicitActive()) {
				pointerGrabs.sendImplicitButton(button);
				return true;
			}
			
			// If clicking on a window at all, the button press should be captured, even if it wasn't passed on to the application
			if(hoveredDisplay != null) return true;
		}
		
		return false;
	}

	@Overwrite
	/* Handle mouse being turned in game
	 * Returns true when the mouse move has been consumed
	 */
	public boolean onMouseTurn(double dx, double dy) {
		if(bridge == null || !bridge.isActive()) return false;
		
		if(pointerCapture == null) {
			// While carrying a window, holding the left mouse button rotates it
			// instead of turning the camera
			if(pointerGrabs.activeExclusiveGrab() instanceof CarryGrab carry && carry.isRotating()) {
				carry.addRotation(dx, dy);
				return true;
			}
			
			return false;
		}
		
		if(pointerCapture instanceof LockedPointerCapture) bridge.sendRelativeMotion(dx, dy);
		return true;
	}

	@Overwrite
	/* Handle mouse scroll input
	 * Returns true when the mouse scroll action has been consumed
	 */
	public boolean onScroll(long windowHandle, double scrollX, double scrollY) {
		extrasEnsureState();
		if(bridge == null || !bridge.isActive()) return false;
		
		boolean ctrlDown = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
				|| InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
		boolean altDown = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
				|| InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
		boolean xHeld = keyDragWindow.isDown();
		
		// X mode: plain wheel changes the window size, Ctrl + wheel changes the distance
		if(pointerGrabs.activeExclusiveGrab() instanceof CarryGrab carriedGrab && carriedGrab.window != null) {
			if(ctrlDown) {
				extrasPulseDistance(extrasChangeDistance(carriedGrab.window, scrollY));
			}
			else {
				extrasResize(carriedGrab.window, -scrollY);
				extrasPulseSize(scrollY);
			}
			saveCurrentPlacement(carriedGrab.window);
			return true;
		}
		
		// X is held over a window without carrying it yet: same controls
		if(xHeld && hoveredDisplay != null && hoveredDisplay.dist >= 0) {
			extrasTrackDisplayDistance(hoveredDisplay.target);
			if(ctrlDown) {
				extrasPulseDistance(extrasChangeDistance(hoveredDisplay.target, scrollY));
			}
			else {
				extrasResize(hoveredDisplay.target, -scrollY);
				extrasPulseSize(scrollY);
			}
			saveCurrentPlacement(hoveredDisplay.target);
			return true;
		}
		
		// Alt + scroll on a hovered window scales it up or down
		if(hoveredDisplay != null && hoveredDisplay.dist >= 0 && altDown) {
			extrasResize(hoveredDisplay.target, -scrollY);
			extrasPulseSize(scrollY);
			saveCurrentPlacement(hoveredDisplay.target);
			return true;
		}
		
		// Scrolling while hovering a following window changes its follow distance
		if(hoveredDisplay != null && hoveredDisplay.dist >= 0 && hoveredDisplay.target.following) {
			hoveredDisplay.target.adjustFollowDistance(scrollY);
			extrasPulseDistance(scrollY > 0 ? 1 : -1);
			return true;
		}
		
		ItemStack useItem = getPlayerUseWindowItem();
		if(useItem != null) {
			WLCToplevel toplevel = getToplevel(useItem);
			if(toplevel != null) {
				WindowDisplay display = getDisplay(toplevel);
				if(display != null) {
					display.adjustAnchorDistance(scrollY);
					extrasPulseDistance(scrollY > 0 ? 1 : -1);
					return true;
				}
			}
		}

		if(pointerGrabs.isExclusiveGrabActive()) {
			pointerGrabs.onScroll(scrollX, scrollY);
			return true;
		}
		
		if(hoveredDisplay != null) {
			if(hoveredDisplay.dist < 0) return true;
			
			bridge.sendScroll(0, -scrollY);
			bridge.sendScroll(1, -scrollX);
			
			WLCAbstractWindow window = hoveredDisplay.target.window;
			if(window instanceof WLCToplevel) bridge.focusSurface((WLCToplevel) window);
			
			return true;
		}
		
		return false;
	}

	@Overwrite
	/* Handle keyboard input
	 * Returns true when the key press action has been consumed
	 * This code just completely naively assumes that the scancode received by GLFW
	 * is also the correct matching Wayland scancode for the default XKBConfig.
	 * For X11 and Wayland hosts, extrasSelf() is a huge hack but should mostly work for now
	 */
	public boolean onKeyPress(long windowHandle, int key, int scancode, int action, int modifiers) {
		if(bridge == null || !bridge.isActive()) return false;
		
		if(key == GLFW.GLFW_KEY_Q && modifiers == GLFW.GLFW_MOD_ALT) {
			if(action == 0) return true;
			
			if(keyboardCaptureMode != KeyboardCaptureMode.HARD_CAPTURE) {
				enableKeyboardCapture(true);
			}
			else {
				disableKeyboardCapture();
			}
			return true;
		}
		
		if(keyboardCaptureMode == KeyboardCaptureMode.NONE) return false;
		
		if((modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) == GLFW.GLFW_MOD_CONTROL
				&& keyboardCaptureMode != KeyboardCaptureMode.NONE) {
			if(key == GLFW.GLFW_KEY_Q) {
				killToplevel(bridge.getMostRecentFocus());
				disableKeyboardCapture();
				return true;
			}
			if(key == GLFW.GLFW_KEY_E) {
				minimizeToplevel(bridge.getMostRecentFocus());
				disableKeyboardCapture();
				return true;
			}
		}
		
		if(keyboardCaptureMode == KeyboardCaptureMode.CAPTURE && key == GLFW.GLFW_KEY_ESCAPE) {
			disableKeyboardCapture();
			return true;
		}
		
		if(action == GLFW.GLFW_PRESS) {
			bridge.pressKey(scancode);
		}
		else if(action == GLFW.GLFW_RELEASE) {
			bridge.releaseKey(scancode);
		}
		
		return true;
	}

	@Unique
	private java.util.Map<WindowDisplay, Vec3> extrasDistanceTargets = new java.util.IdentityHashMap<>();

	@Unique
	private java.util.Map<WindowDisplay, Float> extrasZoomTargets = new java.util.IdentityHashMap<>();

	@Unique
	/* The per-window animation state must never be null, even if a mixin
	 * initialiser was not applied for some reason, so it is created on demand.
	 */
	private void extrasEnsureState() {
		if(extrasDistanceTargets == null) extrasDistanceTargets = new java.util.IdentityHashMap<>();
		if(extrasZoomTargets == null) extrasZoomTargets = new java.util.IdentityHashMap<>();
		if(extrasTracers == null) extrasTracers = new java.util.IdentityHashMap<>();
		if(extrasOrbitPositions == null) extrasOrbitPositions = new java.util.IdentityHashMap<>();
	}

	@Unique
	/* Smoothly resizes a window towards the size the player scrolled to */
	private void extrasTickZoomAnimation(WindowDisplay display) {
		Float target = extrasZoomTargets.get(display);
		if(target == null) return;
		float next = display.zoom + (target - display.zoom) * 0.25f;
		if(Math.abs(target - display.zoom) < 0.004f) {
			display.zoom = target;
			extrasZoomTargets.remove(display);
		}
		else {
			display.zoom = next;
		}
		display.updateGeometry();
	}

	@Unique
	/* Resize a window by wheel steps. When smooth animation is on the size eases
	 * towards the new value instead of jumping there.
	 */
	private void extrasResize(WindowDisplay display, double steps) {
		if(display == null) return;
		if(!ExtrasOptions.smoothWindowAnimation) {
			display.zoomBy(steps);
			return;
		}
		float base = extrasZoomTargets.getOrDefault(display, display.zoom);
		float factor = (float) Math.pow(1.1d, steps);
		extrasZoomTargets.put(display, (float) Math.clamp(base * factor, 0.15d, 4.0d));
	}

	@Unique
	private java.util.Map<WindowDisplay, java.util.ArrayDeque<Vec3>> extrasTracers = new java.util.IdentityHashMap<>();

	@Unique
	/* Smoothly slides a window towards the distance the player scrolled to */
	private void extrasTickDistanceAnimation(WindowDisplay display) {
		Vec3 target = extrasDistanceTargets.get(display);
		if(target == null) return;
		if(pointerGrabs.activeExclusiveGrab() instanceof CarryGrab carry && carry.window == display) {
			extrasDistanceTargets.remove(display);
			return;
		}
		Vec3 next = display.pivot.add(target.subtract(display.pivot).scale(0.22));
		if(next.distanceToSqr(target) < 1.0E-4) {
			display.pivot = target;
			extrasDistanceTargets.remove(display);
		}
		else {
			display.pivot = next;
		}
		display.updateGeometry();
	}

	@Unique
	private void extrasRecordTracer(WindowDisplay display) {
		if(!ExtrasOptions.windowTracers) return;
		if(display.following && extrasOrbitActive()) return;
		java.util.ArrayDeque<Vec3> history = extrasTracers.computeIfAbsent(display, d -> new java.util.ArrayDeque<>());
		Vec3 last = history.peekLast();
		if(last == null || last.distanceToSqr(display.pivot) > 4.0E-4) {
			history.addLast(display.pivot);
			while(history.size() > 28) history.removeFirst();
		}
	}

	@Unique
	private void extrasRenderTracers(LevelRenderContext ctx) {
		if(!ExtrasOptions.windowTracers || extrasTracers.isEmpty()) return;
		Vec3 cameraPos = ctx.levelState().cameraRenderState.pos;
		PoseStack poseStack = ctx.poseStack();
		poseStack.pushPose();
		poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
		for(java.util.Map.Entry<WindowDisplay, java.util.ArrayDeque<Vec3>> entry : extrasTracers.entrySet()) {
			if(entry.getKey().following && extrasOrbitActive()) continue;
			java.util.ArrayDeque<Vec3> history = entry.getValue();
			if(history.size() < 2) continue;
			Vec3[] points = history.toArray(new Vec3[0]);
			RenderUtils.renderLineStrip(poseStack, ctx.submitNodeCollector(), points, extrasTracerColor(entry.getKey()), 2.0f);
		}
		poseStack.popPose();
	}

	@Unique
	private static int extrasTracerColor(WindowDisplay display) {
		String appId = extrasAppId(display);
		int[] colors = AppInfo.colorsFor(appId);
		int rgb = colors != null ? colors[0] & 0xFFFFFF : 0x66CCFF;
		return 0xCC000000 | rgb;
	}

	@Unique
	/* Second-person orbit: in the front view the applications float around the player
	 * as their inventory-style icons.
	 */
	private static boolean extrasOrbitActive() {
		if(!ExtrasOptions.orbitIcons) return false;
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player != null && minecraft.options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
	}

	@Unique
	private static java.util.Map<String, net.minecraft.resources.Identifier> extrasIconCache = new java.util.HashMap<>();

	@Unique
	private static java.util.Set<String> extrasIconMissing = new java.util.HashSet<>();

	@Unique
	/* Icon texture of a window, resolved once per application. Looking it up every
	 * frame re-reads the icon file (and even re-renders SVGs) when an application has
	 * no usable icon, which is what made the orbit stutter.
	 */
	private static net.minecraft.resources.Identifier extrasIconFor(WindowDisplay display) {
		try {
			String appId = extrasAppId(display);
			if(appId == null) return null;
			if(extrasIconCache == null) extrasIconCache = new java.util.HashMap<>();
			if(extrasIconMissing == null) extrasIconMissing = new java.util.HashSet<>();
			net.minecraft.resources.Identifier cached = extrasIconCache.get(appId);
			if(cached != null) return cached;
			if(extrasIconMissing.contains(appId)) return null;
			if(WaylandCraft.instance.xdgManager == null) return null;
			dev.evvie.waylandcraft.desktop.DesktopEntry entry = WaylandCraft.instance.xdgManager.forAppId(appId);
			if(entry == null) {
				extrasIconMissing.add(appId);
				return null;
			}
			net.minecraft.resources.Identifier icon = entry.getIcon();
			if(icon == null) {
				extrasIconMissing.add(appId);
				return null;
			}
			extrasIconCache.put(appId, icon);
			return icon;
		}
		catch(Throwable ignored) {
			return null;
		}
	}

	@Unique
	/* Positions of the orbit icons. Kept apart from the window placement on purpose:
	 * the orbit is a pure decoration, the windows themselves never move for it.
	 */
	private java.util.Map<WindowDisplay, Vec3> extrasOrbitPositions = new java.util.IdentityHashMap<>();

	@Unique
	private boolean extrasOrbitWasActive = false;

	@Unique
	private static java.util.Map<String, java.util.List<Integer>> extrasOrbitPalettes = new java.util.HashMap<>();

	@Unique
	/* Windows that take part in the orbit: only the ones followed with R */
	private java.util.List<WindowDisplay> extrasOrbitDisplays() {
		java.util.List<WindowDisplay> followed = new java.util.ArrayList<>();
		for(WindowDisplay display : displays) {
			if(display.following) followed.add(display);
		}
		return followed;
	}

	@Unique
	private static Vec3 extrasOrbitCenter() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player == null ? Vec3.ZERO : minecraft.player.position().add(0, 1.5, 0);
	}

	@Unique
	/* Animated world position of one orbit icon. Ring, spiral, grid and sphere
	 * patterns are supported; icons ease towards their target so the motion stays
	 * smooth even at a low frame rate.
	 */
	private Vec3 extrasOrbitPosition(WindowDisplay display, Vec3 center, long now, int orbitIndex, int orbitCount) {
		int count = Math.max(1, orbitCount);
		int index = Math.max(0, orbitIndex);
		double time = now / 1400.0;
		int pattern = Math.clamp(ExtrasOptions.orbitPattern, 1, 4);
		Vec3 target;
		
		if(pattern == 2) {
			// Spiral staircase around the player
			double angle = time + index * 0.85;
			double radius = 1.5 + (index % 5) * 0.45;
			target = center.add(Math.cos(angle) * radius, -0.6 + index * 0.45, Math.sin(angle) * radius);
		}
		else if(pattern == 3) {
			// Flat grid of icons in front of the player
			Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
			Vec3 forward = new Vec3(camera.forwardVector()).normalize();
			Vec3 up = new Vec3(camera.upVector()).normalize();
			Vec3 right = forward.cross(up).normalize();
			int columns = Math.clamp(count, 1, 4);
			int column = index % columns;
			int row = index / columns;
			double spacing = 1.1;
			double x = (column - (columns - 1) / 2.0) * spacing;
			double y = -row * spacing + (count / columns) * spacing * 0.5;
			target = center.add(forward.scale(2.5)).add(right.scale(x)).add(up.scale(y));
		}
		else if(pattern == 4) {
			// Slowly rotating sphere
			double golden = Math.PI * (3.0 - Math.sqrt(5.0));
			double phi = index * golden + time * 0.5;
			double theta = Math.acos(1.0 - 2.0 * (index + 0.5) / count);
			double radius = 2.4;
			target = center.add(Math.sin(theta) * Math.cos(phi) * radius, Math.cos(theta) * radius, Math.sin(theta) * Math.sin(phi) * radius);
		}
		else {
			double angle = time + index * (Math.PI * 2.0 / count);
			target = center.add(Math.cos(angle) * 2.3, Math.sin(angle * 2.0) * 0.35, Math.sin(angle) * 2.3);
		}
		
		Vec3 current = extrasOrbitPositions.get(display);
		Vec3 next = current == null ? target : current.add(target.subtract(current).scale(0.12));
		extrasOrbitPositions.put(display, next);
		return next;
	}

	@Unique
	/* Tint of an orbit icon: 0 keeps the natural application icon, the other
	 * palettes colour them by position.
	 */
	private static int extrasOrbitTint(WindowDisplay display, int orbitIndex) {
		int palette = Math.clamp(ExtrasOptions.orbitPalette, 0, 5);
		if(palette == 0) return 0xFFFFFFFF;
		int index = Math.max(0, orbitIndex);
		java.util.List<Integer> colors = extrasOrbitPalette(palette);
		return colors.get(index % colors.size());
	}

	@Unique
	private static java.util.List<Integer> extrasOrbitPalette(int palette) {
		String key = "palette" + palette;
		if(extrasOrbitPalettes == null) extrasOrbitPalettes = new java.util.HashMap<>();
		java.util.List<Integer> cached = extrasOrbitPalettes.get(key);
		if(cached != null) return cached;
		java.util.List<Integer> colors = new java.util.ArrayList<>();
		switch(palette) {
			case 1 -> { // rainbow
				int[] rainbow = {0xFFFF3B30, 0xFFFF9500, 0xFFFFCC00, 0xFF34C759, 0xFF00C7BE, 0xFF30B0C7, 0xFF007AFF, 0xFF5856D6, 0xFFAF52DE, 0xFFFF2D55};
				for(int color : rainbow) colors.add(color);
			}
			case 2 -> { // ocean
				int[] ocean = {0xFF33A1FF, 0xFF00A8CC, 0xFF00E5C0, 0xFF2E7BFF, 0xFF7FD8FF, 0xFF00D1FF};
				for(int color : ocean) colors.add(color);
			}
			case 3 -> { // sunset
				int[] sunset = {0xFFFFB300, 0xFFFF6B00, 0xFFFF4E7A, 0xFFFF2E63, 0xFFFFD166};
				for(int color : sunset) colors.add(color);
			}
			case 4 -> { // forest
				int[] forest = {0xFF7BD389, 0xFF29C46B, 0xFF00A86B, 0xFFB6E36B, 0xFF4CAF50};
				for(int color : forest) colors.add(color);
			}
			default -> colors.add(0xFFFFFFFF);
		}
		extrasOrbitPalettes.put(key, colors);
		return colors;
	}

	@Unique
	/* An arrow hitting a window closes the application behind it */
	private void extrasTickBowCloses() {
		if(!ExtrasOptions.bowClosesWindows) return;
		Minecraft minecraft = Minecraft.getInstance();
		if(minecraft.level == null || minecraft.player == null || bridge == null || !bridge.isActive()) return;
		AABB area = new AABB(minecraft.player.position(), minecraft.player.position()).inflate(64.0);
		for(AbstractArrow arrow : minecraft.level.getEntitiesOfClass(AbstractArrow.class, area)) {
			if(arrow.isRemoved() || !arrow.isAlive()) continue;
			for(WindowDisplay display : new ArrayList<>(displays)) {
				if(!(display.window instanceof WLCToplevel toplevel)) continue;
				if(extrasArrowHitsWindow(display, arrow.position())) {
					extrasSelf().killToplevel(toplevel);
					arrow.discard();
					break;
				}
			}
		}
	}

	@Unique
	private static boolean extrasArrowHitsWindow(WindowDisplay display, Vec3 pos) {
		try {
			if(!display.isValid()) return false;
			Vec3 rel = pos.subtract(display.origin());
			double width = Math.max(1, display.pixelWidth());
			double height = Math.max(1, display.pixelHeight());
			double u = rel.dot(display.localX()) / width;
			double v = rel.dot(display.localY()) / height;
			double w = Math.abs(rel.dot(display.normal()));
			return u >= 0.0 && u <= 1.0 && v >= 0.0 && v <= 1.0 && w <= 0.6;
		}
		catch(Throwable ignored) {
			return false;
		}
	}

}
