package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.displays.WindowDisplay;

/**
 * Fixes a crash in the base mod when the pointer capture overlay is active
 * (Alt+Q) and the cursor does not hit any window: intersect() can return null,
 * but the original code calls result.isMiss() unconditionally.
 */
@Mixin(WaylandCraft.PointerCaptureOverlay.class)
public abstract class PointerCaptureOverlayMixin {

	@Redirect(method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Ldev/evvie/waylandcraft/displays/WindowDisplay$DisplayHitResult;isMiss()Z"))
	private static boolean extrasGuardMiss(WindowDisplay.DisplayHitResult result) {
		return result == null || result.isMiss();
	}
}
