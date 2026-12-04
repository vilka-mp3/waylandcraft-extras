package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import com.google.gson.Gson;
import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import net.minecraft.client.Minecraft;
import dev.evvie.waylandcraft.settings.WaylandCraftSettingsManager.SettingResponder;
import dev.evvie.waylandcraft.settings.WaylandCraftSettingsManager;
import dev.evvie.waylandcraft.settings.WaylandCraftSettings;

@Mixin(WaylandCraftSettingsManager.class)
public abstract class WaylandCraftSettingsManagerMixin {
	@Shadow
	native public void readSettings();

	@Shadow
	native public void writeSettings();

	@Final @Shadow
	private WaylandCraft wlc;

	@Final @Shadow
	private Gson gson;

	@Shadow
	private File settingsDir;

	@Shadow
	private File keymapFile;

	@Shadow
	private File settingsFile;

	@Shadow
	private ArrayList<SettingResponder> responders;

	@Overwrite
	private void init() throws IOException {
		/* Ensure settings directory */
		settingsDir = new File(Minecraft.getInstance().gameDirectory, "waylandcraft");
		if(!settingsDir.exists()) {
			settingsDir.mkdir();
		}
		else if(!settingsDir.isDirectory()) {
			throw new IOException("Waylandcraft settings directory exists but is not a directory");
		}
		
		/* Ensure settings file */
		boolean createSettings = false;
		settingsFile = new File(settingsDir, "settings.json");
		if(!settingsFile.exists()) {
			settingsFile.createNewFile();
			createSettings = true;
		}
		else if(!settingsFile.isFile()) {
			throw new IOException("Waylandcraft settings.json exists but is not a file");
		}
		
		if(createSettings) {
			// Create default settings
			wlc.settings = new WaylandCraftSettings();
		}
		else {
			readSettings();
		}
		
		// One-time migration: hover focus is now on by default for everyone
		java.io.File focusMarker = new java.io.File(settingsDir, "focus-hover-enabled");
		if(!focusMarker.exists()) {
			wlc.settings.focusOnHover = true;
			try { focusMarker.createNewFile(); } catch(IOException ignored) {}
		}
		
		// Ensure the current settings format is written to disk (i.e. when the settings change across versions)
		writeSettings();
	}
}
