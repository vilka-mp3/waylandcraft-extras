package dev.evvie.waylandcraft.extras;

/* Runtime copy of the add-on switches. The settings themselves live in
 * WaylandCraftSettings (added by a mixin) and are read through the settings
 * manager, so this class only avoids doing reflection every frame.
 */
public final class ExtrasOptions {

	public static boolean smoothWindowAnimation = true;
	public static boolean appTooltips = true;
	public static boolean windowTracers = false;
	public static boolean bowClosesWindows = false;
	public static boolean orbitIcons = false;
	public static int orbitIconSize = 90;
	public static int orbitPattern = 1;
	public static int orbitPalette = 0;
	public static boolean appParticleColors = true;

	private ExtrasOptions() {}

	public static void refresh() {
		try {
			dev.evvie.waylandcraft.WaylandCraft wlc = dev.evvie.waylandcraft.WaylandCraft.instance;
			if(wlc == null || wlc.settingsManager == null) return;
			smoothWindowAnimation = wlc.settingsManager.getBooleanSetting("smoothWindowAnimation");
			appTooltips = wlc.settingsManager.getBooleanSetting("appTooltips");
			windowTracers = wlc.settingsManager.getBooleanSetting("windowTracers");
			bowClosesWindows = wlc.settingsManager.getBooleanSetting("bowClosesWindows");
			orbitIcons = wlc.settingsManager.getBooleanSetting("orbitIcons");
			orbitIconSize = wlc.settingsManager.getIntSetting("orbitIconSize");
			orbitPattern = wlc.settingsManager.getIntSetting("orbitPattern");
			orbitPalette = wlc.settingsManager.getIntSetting("orbitPalette");
			appParticleColors = wlc.settingsManager.getBooleanSetting("appParticleColors");
		}
		catch(Throwable ignored) {
			// Settings are not ready yet (early startup) or the mixin is inactive
		}
	}
}
