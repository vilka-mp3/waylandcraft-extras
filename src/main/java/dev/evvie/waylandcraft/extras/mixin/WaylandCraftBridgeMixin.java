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
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.stream.Stream;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.systems.GpuDeviceBackend;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.bridge.dmabuf.DmabufFeedbackData;
import dev.evvie.waylandcraft.bridge.dmabuf.DmabufFormat;
import dev.evvie.waylandcraft.desktop.RawDesktopEntry;
import dev.evvie.waylandcraft.egl.EGL;
import dev.evvie.waylandcraft.egl.EGLHelper;
import dev.evvie.waylandcraft.render.WindowFramebuffer;
import dev.evvie.waylandcraft.utils.CursorShape;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import dev.evvie.waylandcraft.bridge.WaylandCraftBridge.Size;
import dev.evvie.waylandcraft.bridge.WaylandCraftBridge.ResizeRequest;
import dev.evvie.waylandcraft.bridge.WaylandCraftBridge;
import dev.evvie.waylandcraft.bridge.WLCPopup;
import dev.evvie.waylandcraft.bridge.WLCSurface;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.bridge.WindowRequestHandlers;

@Mixin(WaylandCraftBridge.class)
public abstract class WaylandCraftBridgeMixin {
	@Shadow
	native private static void shutdown(long instance);

	@Shadow
	private long instance;

	@Shadow
	private ArrayList<WLCToplevel> toplevels;

	@Shadow
	private ArrayList<WLCPopup> popups;

	@Shadow
	private ArrayList<WLCSurface> surfaces;

	@Shadow
	private LinkedList<WLCToplevel> focusOrder;

	@Shadow
	private ArrayList<WLCToplevel> newToplevels;

	@Shadow
	private @Nullable Integer lastMoveRequestSerial;

	@Shadow
	private @Nullable ResizeRequest lastResizeRequest;

	@Shadow
	public WindowRequestHandlers requestHandlers;

	@Overwrite
	private void shutdownHook() {
		long inst = instance;
		instance = 0;
		if(inst != 0) shutdown(inst);
	}

	@Unique
	/* False once the native bridge has been shut down */
	public boolean isActive() {
		return instance != 0;
	}

	@Unique
	/**
	 * Returns the pid of the Wayland client that owns the given toplevel, or -1 if unknown.
	 * Used by the window manager to be able to kill a misbehaving application.
	 */
	public int getToplevelClientPid(@Nullable WLCToplevel toplevel) {
		if(toplevel == null || !toplevel.isAlive()) return -1;
		return toplevelClientPid(instance, toplevel);
	}

	@Unique
	private static native int toplevelClientPid(long instance, WLCToplevel toplevel);
}
