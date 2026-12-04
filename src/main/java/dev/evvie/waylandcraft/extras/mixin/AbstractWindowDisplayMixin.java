package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.evvie.waylandcraft.math.WorldPlane;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import dev.evvie.waylandcraft.displays.AbstractWindowDisplay;

import dev.evvie.waylandcraft.displays.AbstractWindowDisplay.AttachState;

@Mixin(AbstractWindowDisplay.class)
public abstract class AbstractWindowDisplayMixin {
// How the window is currently attached to the world

	@Shadow
	native public Vec3 normal();

	@Shadow
	native public Vec3 down();

	@Shadow
	native public Vec3 right();

	@Shadow
	// World position of window
	public Vec3 pivot;

	@Unique
	// When enabled, the window rotates towards the player's camera every frame
	public boolean billboard = false;

	@Unique
	// How the window is currently attached. Billboard rotation only applies to FREE windows
	public AttachState attachState = AttachState.FREE;

	@Shadow
	// Window facing direction normal
	protected Vec3 normal;

	@Shadow
	// Window orientation downwards vector, has to be orthogonal to `normal` and normalized
	protected Vec3 down;

	@Shadow
	protected int width;

	@Shadow
	protected int height;

	@Shadow
	protected int geometryX;

	@Shadow
	protected int geometryY;

	@Unique
	private float pixelScaleX = 1.0f;

	@Unique
	private float pixelScaleY = 1.0f;

	@Unique
	/* Window size in pixels, used for drawing outlines */
	public int pixelWidth() {
		return width;
	}

	@Unique
	public int pixelHeight() {
		return height;
	}

	@Overwrite
	public void setPixelScale(float scale) {
		setPixelScale(scale, scale);
	}

	@Unique
	public void setPixelScale(float scaleX, float scaleY) {
		this.pixelScaleX = scaleX;
		this.pixelScaleY = scaleY;
	}

	@Overwrite
	public Vec3 localX() {
		return right().scale(pixelScaleX);
	}

	@Overwrite
	public Vec3 localY() {
		return down.scale(pixelScaleY);
	}
}
