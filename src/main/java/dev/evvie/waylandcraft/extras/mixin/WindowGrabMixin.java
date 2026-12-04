package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.displays.WindowDisplay;
import net.minecraft.world.phys.Vec3;
import dev.evvie.waylandcraft.grabs.WindowGrab;
import dev.evvie.waylandcraft.grabs.GrabDroppedException;
import dev.evvie.waylandcraft.grabs.PointerGrab;

@Mixin(WindowGrab.class)
public abstract class WindowGrabMixin extends PointerGrab {
	protected WindowGrabMixin(int p0) {
		super(p0);
	}



	@Shadow
	native private void checkValid() throws GrabDroppedException;

	@Final @Shadow
	private WindowDisplay window;

	@Overwrite
	public void release(boolean force) throws GrabDroppedException {
		this.checkValid();
		this.window.liftOutOfBlocks();
		WaylandCraft.instance.saveCurrentPlacement(window);
		// Releasing a window from the window manager forgets its per-camera size and
		// falls back to the size the user set in the first person view.
		if(WaylandCraft.instance instanceof dev.evvie.waylandcraft.extras.ExtrasLayoutApi api) {
			api.extrasResetSizeToFirstPerson(window);
		}
	}

	@Overwrite
	public void moveWorld(Vec3 pos, Vec3 view, Vec3 up, float yRot, float xRot) throws GrabDroppedException {
		this.checkValid();
		
		window.doGrabMove(pos, view, up, yRot);
		window.resolveIntoFreeSpace(true);
		window.resolveBlockCollisions();
	}
}
