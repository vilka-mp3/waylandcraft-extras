package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.settings.WaylandCraftSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import dev.evvie.waylandcraft.gui.WaylandCraftSettingsScreen;
import dev.evvie.waylandcraft.gui.SettingsWidget;

@Mixin(WaylandCraftSettingsScreen.class)
public abstract class WaylandCraftSettingsScreenMixin extends Screen {
	protected WaylandCraftSettingsScreenMixin(net.minecraft.network.chat.Component p0) {
		super(p0);
	}



	@Shadow
	native public void createBooleanSettingsWidget(String settingName, Component message);

	@Shadow
	native public void createIntSettingsWidget(String settingName, Component message);

	@Shadow
	native public void createTextSettingsWidget(String settingName, Component message);

	@Shadow
	private WaylandCraft wlc;

	@Shadow
	private ScrollableLayout layout;

	@Shadow
	private ArrayList<SettingsWidget> settingsWidgets;

	@Overwrite
	private void createSettings() {
		settingsWidgets.clear();
		
		createIntSettingsWidget(WaylandCraftSettings.PIXELS_PER_BLOCK, Component.translatable("waylandcraft.setting.pixels_per_block"));
		createBooleanSettingsWidget(WaylandCraftSettings.FOCUS_ON_HOVER, Component.translatable("waylandcraft.setting.focus_on_hover"));
		createTextSettingsWidget(WaylandCraftSettings.TERMINAL_CHOICE, Component.translatable("waylandcraft.setting.terminal"));
		createBooleanSettingsWidget(WaylandCraftSettings.DETACH_CURSOR, Component.translatable("waylandcraft.setting.detach_cursor"));
		createBooleanSettingsWidget(WaylandCraftSettings.FACE_ME_BY_DEFAULT, Component.translatable("waylandcraft.setting.face_me"));
		createTextSettingsWidget(WaylandCraftSettings.FOLLOW_SIDE, Component.translatable("waylandcraft.setting.follow_side"));
		createIntSettingsWidget(WaylandCraftSettings.FOLLOW_SCALE_PERCENT, Component.translatable("waylandcraft.setting.follow_3rd_scale"));
		createBooleanSettingsWidget(WaylandCraftSettings.FOLLOW_EDGE, Component.translatable("waylandcraft.setting.follow_edge"));
		createIntSettingsWidget(WaylandCraftSettings.FOLLOW_DISTANCE, Component.translatable("waylandcraft.setting.follow_distance"));
		createIntSettingsWidget(WaylandCraftSettings.FOLLOW_GRID_COLUMNS, Component.translatable("waylandcraft.setting.follow_grid_columns"));
		createIntSettingsWidget(WaylandCraftSettings.FOLLOW_GRID_SPACING, Component.translatable("waylandcraft.setting.follow_grid_spacing"));
		createIntSettingsWidget(WaylandCraftSettings.FOLLOW_FRONT_SCALE_PERCENT, Component.translatable("waylandcraft.setting.follow_front_scale"));
		
	}
}
