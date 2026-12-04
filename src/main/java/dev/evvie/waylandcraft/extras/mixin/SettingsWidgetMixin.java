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
import org.lwjgl.glfw.GLFW;
import dev.evvie.waylandcraft.WaylandCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import dev.evvie.waylandcraft.gui.SettingsWidget.ControlElement;
import dev.evvie.waylandcraft.gui.SettingsWidget.BooleanControlElement;
import dev.evvie.waylandcraft.gui.SettingsWidget.IntControlElement;
import dev.evvie.waylandcraft.gui.SettingsWidget.TextControlElement;
import dev.evvie.waylandcraft.gui.SettingsWidget;
import dev.evvie.waylandcraft.gui.GuiStyle;

@Mixin(SettingsWidget.class)
public abstract class SettingsWidgetMixin extends AbstractWidget {
	protected SettingsWidgetMixin(int p0, int p1, int p2, int p3, net.minecraft.network.chat.Component p4) {
		super(p0, p1, p2, p3, p4);
	}



	@Final @Shadow
	// Standard widget width, height
	public static int WIDTH;

	@Final @Shadow
	public static int HEIGHT;

	@Final @Shadow
	// Width of the interactable element in the widget
	private static int ELEMENT_WIDTH;

	@Final @Shadow
	public ControlElement control;

	@Shadow
	protected WaylandCraft wlc;

	@Overwrite
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		Font font = Minecraft.getInstance().font;
		
		int x = getX();
		int y = getY();
		int width = getWidth();
		int height = getHeight();
		int totalElementWidth = ELEMENT_WIDTH;
		int textPad = (height - font.lineHeight) / 2;
		
		GuiStyle.panel(graphics, x, y, width, height);
		
		graphics.enableScissor(x, y, x + width - totalElementWidth - textPad, y + height);
		graphics.text(font, message, x + textPad, y + textPad, ARGB.white(1.0f), active);
		graphics.disableScissor();
		
		int elemPad = 5;
		
		int elemX = x + width - totalElementWidth + elemPad;
		int elemY = y + elemPad;
		int elemWidth = totalElementWidth - elemPad * 2;
		int elemHeight = height - elemPad * 2;
		
		control.setPosSize(elemX, elemY, elemWidth, elemHeight);
		control.setFocused(this.isFocused());
		control.extractControlElement(graphics, mouseX, mouseY, a);
	}
}
