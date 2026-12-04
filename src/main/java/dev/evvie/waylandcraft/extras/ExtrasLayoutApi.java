package dev.evvie.waylandcraft.extras;

import dev.evvie.waylandcraft.displays.WindowDisplay;

/** Extra operations on WaylandCraft that are provided by WaylandCraft Extras. */
public interface ExtrasLayoutApi {

	/**
	 * Drops the remembered window size of every camera profile and uses the size
	 * that was stored for the first person view instead.
	 */
	void extrasResetSizeToFirstPerson(WindowDisplay display);
}
