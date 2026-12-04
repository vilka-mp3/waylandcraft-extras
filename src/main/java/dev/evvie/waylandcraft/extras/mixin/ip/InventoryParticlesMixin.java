package dev.evvie.waylandcraft.extras.mixin.ip;

import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.extras.AppInfo;
import dev.evvie.waylandcraft.extras.ExtrasOptions;
import net.minecraft.world.item.ItemStack;

/* Optional integration with the "Inventory Particles" mod: for WaylandCraft window
 * items the two dominant colours of the application icon are used for the particles.
 * The mixin config is marked as not required, so the game works without that mod.
 */
@Mixin(targets = "net.lopymine.ip.utils.NbtUtils")
public class InventoryParticlesMixin {

	@Inject(method = "getColorsFromStack", at = @At("HEAD"), cancellable = true, remap = false)
	private static void extrasAppColors(ItemStack stack, CallbackInfoReturnable<Optional<Integer[]>> cir) {
		if(!ExtrasOptions.appParticleColors) return;
		try {
			WLCToplevel toplevel = WaylandCraft.getToplevel(stack);
			if(toplevel == null) return;
			int[] colors = AppInfo.colorsFor(toplevel.appID);
			if(colors == null || colors.length < 2) return;
			cir.setReturnValue(Optional.of(new Integer[] { colors[0], colors[1] }));
		}
		catch(Throwable ignored) {
			// Never break the inventory if something goes wrong here
		}
	}
}
