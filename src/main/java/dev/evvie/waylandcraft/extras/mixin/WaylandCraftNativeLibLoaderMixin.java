package dev.evvie.waylandcraft.extras.mixin;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

import org.lwjgl.system.Platform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.bridge.WaylandCraftNativeLibLoader;

/**
 * Replaces the native library shipped by the base WaylandCraft mod with the
 * build that belongs to WaylandCraft Extras.
 *
 * The extras build is a superset of the base library: it contains every base
 * entry point plus the additions used by this mod (toplevel client pid, safer
 * event dispatch, application profile isolation). Loading it instead of the
 * base library keeps both mods on the same native state instead of starting a
 * second compositor.
 */
@Mixin(WaylandCraftNativeLibLoader.class)
public abstract class WaylandCraftNativeLibLoaderMixin {

	private static final String EXTRAS_LIB = "/libwaylandcraft-extras-linux-x86_64.so";

	@Overwrite
	private static void loadLib() {
		if(Platform.getArchitecture() != Platform.Architecture.X64) {
			WaylandCraftCommon.LOGGER.warn("WaylandCraft Extras has no native library for this architecture, falling back to the base one");
			System.loadLibrary("waylandcraft");
			return;
		}

		try(InputStream stream = WaylandCraftNativeLibLoader.class.getResourceAsStream(EXTRAS_LIB)) {
			if(stream == null) {
				WaylandCraftCommon.LOGGER.warn("WaylandCraft Extras native library is missing from the jar, falling back to the base one");
				System.loadLibrary("waylandcraft");
				return;
			}

			File temp = File.createTempFile("waylandcraft-extras-", "-libwaylandcraft.so");
			temp.deleteOnExit();
			try(FileOutputStream out = new FileOutputStream(temp)) {
				stream.transferTo(out);
			}

			System.load(temp.getAbsolutePath());
			WaylandCraftCommon.LOGGER.info("Loaded native library from WaylandCraft Extras");
		}
		catch(Exception e) {
			WaylandCraftCommon.LOGGER.error("Failed to load the WaylandCraft Extras native library", e);
			System.loadLibrary("waylandcraft");
		}
	}
}
