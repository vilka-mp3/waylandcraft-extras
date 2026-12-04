package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.desktop.DesktopEntry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import dev.evvie.waylandcraft.gui.AppLauncherScreen.RankedDesktopEntry;
import dev.evvie.waylandcraft.gui.AppLauncherScreen.Category;
import dev.evvie.waylandcraft.gui.AppLauncherScreen;
import dev.evvie.waylandcraft.gui.AppListWidget;
import dev.evvie.waylandcraft.gui.CategorySelectorWidget;
import dev.evvie.waylandcraft.gui.GuiStyle;

@Mixin(AppLauncherScreen.class)
public abstract class AppLauncherScreenMixin extends Screen {
	protected AppLauncherScreenMixin(net.minecraft.network.chat.Component p0) {
		super(p0);
	}



	@Shadow
	native private void clearSearch();

	@Shadow
	native private int entryMatchesStrScore(DesktopEntry entry, String str);

	@Unique
	private AppLauncherScreen extrasSelf() {
		return (AppLauncherScreen)(Object)this;
	}

	@Shadow
	private WaylandCraft wlc;

	@Shadow
	private AppListWidget list;

	@Shadow
	private CategorySelectorWidget categorySelector;

	@Shadow
	private EditBox searchBox;

	@Shadow
	private Component header;

	@Unique
	private int mode = 0;

	@Unique
	// 0 = all, 1 = recent, 2 = favorites
	private String categoryFilter = null;

	@Unique
	private String searchText = "";

	@Unique
	private int listX, listY, listWidth, listHeight;

	@Unique
	private Button modeAll, modeRecent, modeFavorites;

	@Shadow
	private ArrayList<Category> categories;

	@Overwrite
	protected void init() {
		int listWidth = AppListWidget.ELEMENT_WIDTH;
		int listHeight = 170;
		int listX = width / 2 - listWidth / 2;
		int listY = height / 2 - listHeight / 2;
		
		this.listX = listX;
		this.listY = listY;
		this.listWidth = listWidth;
		this.listHeight = listHeight;
		
		list = new AppListWidget(extrasSelf()::launch, Component.translatable("waylandcraft.gui.app_list"));
		list.setRectangle(listWidth, listHeight, listX, listY);
		this.addRenderableWidget(this.list);
		
		// Search box is not added to widgets for custom focus / key enter rules
		searchBox = new EditBox(font, listX, listY - 25, listWidth, 20, Component.translatable("waylandcraft.gui.search"));
		searchBox.setResponder(extrasSelf()::filterSetEntries);
		searchBox.setFocused(true); // Eternally focused
		
		int modeY = listY - 52;
		int modeWidth = (listWidth - 8) / 3;
		modeAll = Button.builder(Component.translatable("waylandcraft.gui.mode_all"), (b) -> setMode(0))
				.pos(listX, modeY).size(modeWidth, 18).build();
		modeRecent = Button.builder(Component.translatable("waylandcraft.gui.mode_recent"), (b) -> setMode(1))
				.pos(listX + modeWidth + 4, modeY).size(modeWidth, 18).build();
		modeFavorites = Button.builder(Component.translatable("waylandcraft.gui.mode_favorites"), (b) -> setMode(2))
				.pos(listX + (modeWidth + 4) * 2, modeY).size(modeWidth, 18).build();
		addRenderableWidget(modeAll);
		addRenderableWidget(modeRecent);
		addRenderableWidget(modeFavorites);
		
		createCategories();
		
		int categoryButtonSize = 23;
		int catSelW = categoryButtonSize * 2;
		List<CategorySelectorWidget.Entry> categoryEntries = categories.stream().map((category) -> new CategorySelectorWidget.Entry(category.title, category.icon)).toList();
		categorySelector = new CategorySelectorWidget(Component.translatable("waylandcraft.gui.categories"), extrasSelf()::filterSetCategory, categoryEntries);
		categorySelector.setElementSize(categoryButtonSize);
		categorySelector.setRectangle(catSelW, listHeight + 25, listX - catSelW - 10, listY - 25);
		this.addRenderableWidget(categorySelector);
		
		refresh();
	}

	@Unique
	private void setMode(int mode) {
		this.mode = mode;
		this.categoryFilter = null;
		clearSearch();
		refresh();
	}

	@Overwrite
	private void filterSetCategory(int idx) {
		clearSearch();
		this.mode = 0;
		this.categoryFilter = idx < 0 ? null : categories.get(idx).name;
		refresh();
	}

	@Unique
	/* App launcher mode: all / recent / favorites */
	private void refresh() {
		List<DesktopEntry> all = wlc.xdgManager.entries().stream().filter((e) -> e.visible).toList();
		List<DesktopEntry> base;
		Component title;
		
		if(mode == 2) {
			base = resolveApps(wlc.getFavoriteApps(), all);
			title = Component.translatable("waylandcraft.gui.mode_favorites");
		}
		else if(mode == 1) {
			base = resolveApps(wlc.getRecentApps(), all);
			title = Component.translatable("waylandcraft.gui.mode_recent");
		}
		else if(categoryFilter != null && !categoryFilter.isEmpty()) {
			base = all.stream().filter((e) -> Arrays.stream(e.categories).anyMatch((c) -> c.equals(categoryFilter))).toList();
			title = categories.stream().filter((c) -> c.name.equals(categoryFilter)).map((c) -> c.title).findFirst()
					.orElse(Component.translatable("waylandcraft.gui.mode_all"));
		}
		else {
			base = all;
			title = Component.translatable("waylandcraft.gui.mode_all");
		}
		
		String filter = searchText.trim();
		List<DesktopEntry> entries;
		if(filter.isEmpty()) {
			entries = sortEntries(base);
		}
		else {
			entries = base.stream()
					.map((entry) -> new RankedDesktopEntry(entry, entryMatchesStrScore(entry, filter)))
					.filter((r) -> r.score > 0)
					.sorted((r1, r2) -> r2.score - r1.score)
					.map((r) -> r.entry)
					.toList();
			title = Component.translatable("waylandcraft.gui.search");
		}
		
		list.setEntries(entries);
		header = title;
	}

	@Unique
	private List<DesktopEntry> resolveApps(String[] ids, List<DesktopEntry> all) {
		ArrayList<DesktopEntry> resolved = new ArrayList<DesktopEntry>();
		for(String id : ids) {
			for(DesktopEntry entry : all) {
				if(entry.appId.equals(id)) {
					resolved.add(entry);
					break;
				}
			}
		}
		return resolved;
	}

	@Unique
	private List<DesktopEntry> sortEntries(List<DesktopEntry> entries) {
		List<String> favorites = Arrays.asList(wlc.getFavoriteApps());
		List<String> recent = Arrays.asList(wlc.getRecentApps());
		
		return entries.stream().sorted((a, b) -> {
			int af = favorites.indexOf(a.appId);
			int bf = favorites.indexOf(b.appId);
			if((af >= 0) != (bf >= 0)) return af >= 0 ? -1 : 1;
			if(af >= 0) return Integer.compare(af, bf);
			
			int ar = recent.indexOf(a.appId);
			int br = recent.indexOf(b.appId);
			if((ar >= 0) != (br >= 0)) return ar >= 0 ? -1 : 1;
			if(ar >= 0) return Integer.compare(ar, br);
			
			return String.CASE_INSENSITIVE_ORDER.compare(String.valueOf(a.name), String.valueOf(b.name));
		}).toList();
	}

	@Overwrite
	private void filterSetEntries(String filter) {
		this.searchText = filter != null ? filter : "";
		refresh();
	}

	@Overwrite
	public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
		GuiStyle.panel(context, listX - 12, listY - 62, listWidth + 24, listHeight + 74);
		GuiStyle.accentLine(context, listX - 6, listY - 62, listWidth + 12);
		
		super.extractRenderState(context, mouseX, mouseY, partialTicks);
		searchBox.extractRenderState(context, mouseX, mouseY, partialTicks);
		
		int titleY = Math.max(8, listY - 84);
		context.text(font, header, width / 2 - font.width(header) / 2, titleY, GuiStyle.TEXT);
	}

	@Overwrite
	public void launch(DesktopEntry entry) {
		wlc.recordRecentApp(entry.appId);
		wlc.bridge.execApp(entry.appId);
		this.onClose();
	}

	@Overwrite
	private void createCategories() {
		this.categories = new ArrayList<Category>();
		categories.add(new Category("AudioVideo", Component.translatable("waylandcraft.category.multimedia"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/multimedia"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Audio", Component.translatable("waylandcraft.category.audio"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/music"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Video", Component.translatable("waylandcraft.category.video"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/video"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Development", Component.translatable("waylandcraft.category.development"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/development"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Education", Component.translatable("waylandcraft.category.education"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/education"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("HealthFitness", Component.translatable("waylandcraft.category.health_fitness"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/healthfitness"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Game", Component.translatable("waylandcraft.category.games"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/game"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Graphics", Component.translatable("waylandcraft.category.graphics"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/graphics"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Network", Component.translatable("waylandcraft.category.network"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/network"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Office", Component.translatable("waylandcraft.category.office"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/office"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Science", Component.translatable("waylandcraft.category.science"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/science"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Settings", Component.translatable("waylandcraft.category.settings"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/settings"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("System", Component.translatable("waylandcraft.category.system"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/system"), new ArrayList<DesktopEntry>()));
		categories.add(new Category("Utility", Component.translatable("waylandcraft.category.utility"), Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "categories/utility"), new ArrayList<DesktopEntry>()));
	}
}
