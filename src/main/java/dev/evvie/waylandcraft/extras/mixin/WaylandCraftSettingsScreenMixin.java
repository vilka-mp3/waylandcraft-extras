package dev.evvie.waylandcraft.extras.mixin;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.extras.ExtrasLang;
import dev.evvie.waylandcraft.gui.SettingsWidget;
import dev.evvie.waylandcraft.gui.WaylandCraftSettingsScreen;
import dev.evvie.waylandcraft.settings.WaylandCraftSettings;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/* Replaces the flat settings list with a compact, sectioned editor:
 * General, First person and Third person. The add-on starts in English;
 * the "Russian language" switch turns the add-on text into Russian.
 */
@Mixin(WaylandCraftSettingsScreen.class)
public abstract class WaylandCraftSettingsScreenMixin extends Screen {

	protected WaylandCraftSettingsScreenMixin(Component p0) {
		super(p0);
	}

	@Shadow
	private WaylandCraft wlc;

	@Shadow
	private ScrollableLayout layout;

	@Shadow
	private ArrayList<SettingsWidget> settingsWidgets;

	@Unique
	private void extrasSection(LinearLayout content, String text) {
		content.addChild(new StringWidget(Component.literal(text), font));
	}

	@Unique
	private void extrasBool(LinearLayout content, String settingName, String text) {
		SettingsWidget widget = SettingsWidget.createBooleanWidget(wlc, settingName, Component.literal(text));
		settingsWidgets.add(widget);
		content.addChild(widget);
	}

	@Unique
	private void extrasInt(LinearLayout content, String settingName, String text) {
		SettingsWidget widget = SettingsWidget.createIntWidget(wlc, settingName, Component.literal(text));
		settingsWidgets.add(widget);
		content.addChild(widget);
	}

	@Unique
	private void extrasText(LinearLayout content, String settingName, String text) {
		SettingsWidget widget = SettingsWidget.createTextWidget(wlc, settingName, Component.literal(text));
		settingsWidgets.add(widget);
		content.addChild(widget);
	}

	@Overwrite
	protected void init() {
		settingsWidgets.clear();

		LinearLayout content = LinearLayout.vertical().spacing(5);

		extrasSection(content, ExtrasLang.tr("General", "Общие"));
		extrasBool(content, WaylandCraftSettings.FOCUS_ON_HOVER,
				ExtrasLang.tr("Focus window on hover", "Фокусировать окно при наведении"));
		extrasInt(content, WaylandCraftSettings.PIXELS_PER_BLOCK,
				ExtrasLang.tr("Screen pixels per block", "Пикселей экрана на блок"));
		extrasText(content, WaylandCraftSettings.TERMINAL_CHOICE,
				ExtrasLang.tr("Default terminal", "Терминал по умолчанию"));
		extrasBool(content, WaylandCraftSettings.DETACH_CURSOR,
				ExtrasLang.tr("Detach cursor in capture mode", "Отделять курсор в режиме захвата"));
		extrasBool(content, "modLanguageRussian",
				ExtrasLang.tr("Russian language (reopen settings)", "Русский язык (переоткрой настройки)"));

		extrasSection(content, ExtrasLang.tr("First person", "Первое лицо"));
		extrasBool(content, WaylandCraftSettings.FACE_ME_BY_DEFAULT,
				ExtrasLang.tr("Windows always look at me", "Окна всегда смотрят на меня"));

		extrasSection(content, ExtrasLang.tr("Third person", "Третье лицо"));
		extrasText(content, WaylandCraftSettings.FOLLOW_SIDE,
				ExtrasLang.tr("Follow side (right/left/behind)", "Сторона следования (right/left/behind)"));
		extrasInt(content, WaylandCraftSettings.FOLLOW_SCALE_PERCENT,
				ExtrasLang.tr("Follow window size (%)", "Размер окна при следовании (%)"));
		extrasBool(content, WaylandCraftSettings.FOLLOW_EDGE,
				ExtrasLang.tr("Followed window goes to the screen edge", "Уводить окно к краю экрана"));
		extrasInt(content, WaylandCraftSettings.FOLLOW_DISTANCE,
				ExtrasLang.tr("Follow distance (blocks)", "Дистанция следования (блоки)"));

		FrameLayout header = new FrameLayout(0, 0, width, 25);
		header.addChild(new StringWidget(title, font), LayoutSettings.defaults().align(0.5f, 0.5f));
		header.arrangeElements();
		header.visitWidgets((w) -> addRenderableWidget(w));

		layout = new ScrollableLayout(minecraft, content, height - 75);
		layout.setPosition(width / 2 - SettingsWidget.WIDTH / 2 - 25 / 2, 50);
		layout.arrangeElements();
		layout.visitWidgets((w) -> addRenderableWidget(w));
	}

	@Overwrite
	public void removed() {
		for(SettingsWidget widget : settingsWidgets) {
			widget.saveValue();
		}
		// The language switch may have been toggled: drop the cached translation
		ExtrasLang.refresh();
	}
}
