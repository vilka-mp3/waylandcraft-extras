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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/* Settings screen with tabs: General, First person, Third person and Fun.
 * The add-on starts in English; "Russian language" switches its own texts.
 */
@Mixin(WaylandCraftSettingsScreen.class)
public abstract class WaylandCraftSettingsScreenMixin extends Screen {

	@Unique
	private static int extrasSelectedTab = 0;

	@Shadow
	private WaylandCraft wlc;

	@Shadow
	private ScrollableLayout layout;

	@Shadow
	private ArrayList<SettingsWidget> settingsWidgets;

	protected WaylandCraftSettingsScreenMixin(Component p0) {
		super(p0);
	}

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

	@Unique
	private static String tr(String english, String russian) {
		return ExtrasLang.tr(english, russian);
	}

	@Overwrite
	protected void init() {
		settingsWidgets.clear();

		String[] tabs = {
				tr("General", "Общие"),
				tr("First person", "1-е лицо"),
				tr("Third person", "3-е лицо"),
				tr("Fun", "Fun")
		};
		int tabsWidth = Math.min(420, Math.max(320, width - 40));
		int tabWidth = tabsWidth / tabs.length;
		int tabsX = width / 2 - tabsWidth / 2;
		for(int i = 0; i < tabs.length; i++) {
			final int index = i;
			Button button = Button.builder(Component.literal(tabs[i]), b -> {
				extrasSelectedTab = index;
				rebuildWidgets();
			}).bounds(tabsX + i * tabWidth, 26, tabWidth - 4, 20).build();
			button.active = extrasSelectedTab != i;
			addRenderableWidget(button);
		}

		FrameLayout header = new FrameLayout(0, 0, width, 22);
		header.addChild(new StringWidget(title, font), LayoutSettings.defaults().align(0.5f, 0.5f));
		header.arrangeElements();
		header.visitWidgets(w -> addRenderableWidget(w));

		LinearLayout content = LinearLayout.vertical().spacing(5);
		switch(extrasSelectedTab) {
			case 1 -> buildFirstPersonTab(content);
			case 2 -> buildThirdPersonTab(content);
			case 3 -> buildFunTab(content);
			default -> buildGeneralTab(content);
		}

		layout = new ScrollableLayout(minecraft, content, height - 90);
		layout.setPosition(width / 2 - SettingsWidget.WIDTH / 2 - 12, 56);
		layout.arrangeElements();
		layout.visitWidgets(w -> addRenderableWidget(w));
	}

	@Unique
	private void buildGeneralTab(LinearLayout content) {
		extrasBool(content, WaylandCraftSettings.FOCUS_ON_HOVER,
				tr("Focus window on hover", "Фокусировать окно при наведении"));
		extrasInt(content, WaylandCraftSettings.PIXELS_PER_BLOCK,
				tr("Screen pixels per block", "Пикселей экрана на блок"));
		extrasText(content, WaylandCraftSettings.TERMINAL_CHOICE,
				tr("Default terminal", "Терминал по умолчанию"));
		extrasBool(content, WaylandCraftSettings.DETACH_CURSOR,
				tr("Detach cursor in capture mode", "Отделять курсор в режиме захвата"));
		extrasBool(content, "appTooltips",
				tr("App info tooltips on window items", "Инфо о приложении в тултипах окон"));
		extrasBool(content, "smoothWindowAnimation",
				tr("Smooth size/distance animation", "Плавная анимация размера/дистанции"));
		extrasBool(content, "modLanguageRussian",
				tr("Russian language (reopen settings)", "Русский язык (переоткрой настройки)"));
	}

	@Unique
	private void buildFirstPersonTab(LinearLayout content) {
		extrasBool(content, WaylandCraftSettings.FACE_ME_BY_DEFAULT,
				tr("Windows always look at me", "Окна всегда смотрят на меня"));
	}

	@Unique
	private void buildThirdPersonTab(LinearLayout content) {
		extrasText(content, WaylandCraftSettings.FOLLOW_SIDE,
				tr("Follow side (right/left/behind)", "Сторона следования (right/left/behind)"));
		extrasInt(content, WaylandCraftSettings.FOLLOW_SCALE_PERCENT,
				tr("Follow window size (%)", "Размер окна при следовании (%)"));
		extrasBool(content, WaylandCraftSettings.FOLLOW_EDGE,
				tr("Followed window goes to the screen edge", "Уводить окно к краю экрана"));
		extrasInt(content, WaylandCraftSettings.FOLLOW_DISTANCE,
				tr("Follow distance (blocks)", "Дистанция следования (блоки)"));
	}

	@Unique
	private void buildFunTab(LinearLayout content) {
		extrasSection(content, tr("Experiments", "Эксперименты"));
		extrasBool(content, "bowClosesWindows",
				tr("Arrows close applications", "Стрелы закрывают приложения"));
		extrasBool(content, "windowTracers",
				tr("Window tracers (ribbon behind moving windows)", "Трейсеры окон (лента за движущимися окнами)"));
		extrasBool(content, "appParticleColors",
				tr("Use app colours for Inventory Particles", "Цвета приложения для Inventory Particles"));
		extrasBool(content, "orbitIcons",
				tr("Orbit icons in front view (2nd person)", "Иконки по орбите в виде спереди (2-е лицо)"));
		extrasInt(content, "orbitIconSize",
				tr("Orbit icon size (%)", "Размер иконок в орбите (%)"));
		extrasInt(content, "orbitPattern",
				tr("Orbit pattern: 1 ring, 2 spiral, 3 grid, 4 sphere", "Узор орбиты: 1 кольцо, 2 спираль, 3 сетка, 4 сфера"));
		extrasInt(content, "orbitPalette",
				tr("Orbit palette: 0 natural, 1 rainbow, 2 ocean, 3 sunset, 4 forest, 5 mono", "Палитра орбиты: 0 обычные, 1 радуга, 2 океан, 3 закат, 4 лес, 5 моно"));
	}

	@Overwrite
	public void removed() {
		for(SettingsWidget widget : settingsWidgets) {
			widget.saveValue();
		}
		ExtrasLang.refresh();
		dev.evvie.waylandcraft.extras.ExtrasOptions.refresh();
	}
}
