package dev.evvie.waylandcraft.extras;

import dev.evvie.waylandcraft.WaylandCraft;

/* Text added by WaylandCraft Extras.
 *
 * The add-on starts in English and can be switched to Russian in the settings
 * screen (General -> "Russian language"). The base mod keeps following the
 * normal Minecraft language setting.
 */
public final class ExtrasLang {

	private static final String SETTING = "modLanguageRussian";

	private static Boolean russian = null;

	private ExtrasLang() {}

	public static boolean isRussian() {
		Boolean cached = russian;
		if(cached != null) return cached;

		boolean value = false;
		try {
			WaylandCraft wlc = WaylandCraft.instance;
			if(wlc != null && wlc.settingsManager != null) {
				value = wlc.settingsManager.getBooleanSetting(SETTING);
			}
		}
		catch(Throwable ignored) {
			// Settings are not ready yet (very early call): fall back to English
		}
		russian = value;
		return value;
	}

	public static void refresh() {
		russian = null;
	}

	public static String tr(String english, String russian) {
		return isRussian() ? russian : english;
	}
}
