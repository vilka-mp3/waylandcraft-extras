package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import org.jetbrains.annotations.Nullable;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.settings.WaylandCraftSettings;
import dev.evvie.waylandcraft.settings.ExtrasSettings;

@Mixin(WaylandCraftSettings.class)
public abstract class WaylandCraftSettingsMixin {
	@Shadow
	/* The settings fields shouldn't have a modifier so that they're package-private.
	 * This avoids code directly setting the values.
	 */
	
	int pixelsPerBlock;

	@Shadow
	boolean focusOnHover;

	@Shadow
	String terminalChoice;

	@Shadow
	boolean detachCursor;

	@Unique
	boolean faceMeByDefault = false;

	@Unique
	boolean modLanguageRussian = false;

	@Unique
	boolean smoothWindowAnimation = true;

	@Unique
	boolean appTooltips = true;

	@Unique
	boolean windowTracers = false;

	@Unique
	boolean bowClosesWindows = false;

	@Unique
	boolean orbitIcons = false;

	@Unique
	int orbitIconSize = 90;

	@Unique
	int orbitPattern = 1;

	@Unique
	int orbitPalette = 0;

	@Unique
	boolean appParticleColors = true;

	@Unique
	String followSide = "right";

	@Unique
	int followScalePercent = 60;

	@Unique
	boolean followEdge = true;

	@Unique
	int followDistance = 2;

	@Unique
	int followGridColumns = 2;

	@Unique
	int followGridSpacing = 2;

	@Unique
	int followFrontScalePercent = 80;

	@Unique
	String favoriteApps = "[]";

	@Unique
	String recentApps = "[]";

	@Unique
	String windowLayout = "{}";

	@Final @Shadow
	/* This is where the field names go to avoid typos */
	public static String PIXELS_PER_BLOCK;

	@Final @Shadow
	public static String FOCUS_ON_HOVER;

	@Final @Shadow
	public static String TERMINAL_CHOICE;

	@Final @Shadow
	public static String DETACH_CURSOR;

	@Final @Shadow
	public static String[] SETTINGS;

	@Unique
	public boolean getFaceMeByDefault() {
		return faceMeByDefault;
	}

	@Unique
	public String getFollowSide() {
		return followSide;
	}

	@Unique
	public int getFollowScalePercent() {
		return followScalePercent;
	}

	@Unique
	public boolean getFollowEdge() {
		return followEdge;
	}

	@Unique
	public int getFollowDistance() {
		return followDistance;
	}

	@Unique
	public int getFollowGridColumns() {
		return followGridColumns;
	}

	@Unique
	public int getFollowGridSpacing() {
		return followGridSpacing;
	}

	@Unique
	public int getFollowFrontScalePercent() {
		return followFrontScalePercent;
	}

	@Unique
	public String getFavoriteApps() {
		return favoriteApps;
	}

	@Unique
	public String getRecentApps() {
		return recentApps;
	}

	@Unique
	public String getWindowLayout() {
		return windowLayout;
	}
}
