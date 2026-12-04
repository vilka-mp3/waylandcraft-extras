package dev.evvie.waylandcraft.extras;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.gui.WaylandCraftSettingsScreen;
import net.minecraft.client.gui.screens.Screen;

/* "Settings" button in Mod Menu opens the WaylandCraft settings screen together
 * with the extras (General / First person / Third person).
 */
public class ModMenuIntegration implements ModMenuApi {

	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> {
			WaylandCraft wlc = WaylandCraft.instance;
			if(wlc == null) return parent;
			return new WaylandCraftSettingsScreen(wlc);
		};
	}
}
