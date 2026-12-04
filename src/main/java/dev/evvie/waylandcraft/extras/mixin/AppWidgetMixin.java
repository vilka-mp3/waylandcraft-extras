package dev.evvie.waylandcraft.extras.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;
import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.WaylandCraftCommon;
import dev.evvie.waylandcraft.desktop.DesktopEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import dev.evvie.waylandcraft.gui.AppWidget;
import dev.evvie.waylandcraft.gui.GuiStyle;

@Mixin(AppWidget.class)
public abstract class AppWidgetMixin extends AbstractWidget {
	protected AppWidgetMixin(int p0, int p1, int p2, int p3, net.minecraft.network.chat.Component p4) {
		super(p0, p1, p2, p3, p4);
	}



	@Shadow
	native private static String getTitle(DesktopEntry entry);

	@Shadow
	native public void launch();

	@Unique
	private static final Identifier STAR = Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "textures/gui/star.png");

	@Unique
	private static final Identifier STAR_FILLED = Identifier.fromNamespaceAndPath(WaylandCraftCommon.MOD_ID, "textures/gui/star_filled.png");

	@Unique
	private static final int STAR_SIZE = 12;

	@Unique
	private static final int STAR_RIGHT_PAD = 5;

	@Final @Shadow
	public DesktopEntry entry;

	@Shadow
	private Consumer<DesktopEntry> launchAction;

	@Shadow
	private Font font;

	@Unique
	private int starX() {
		return getX() + 1 + getWidth() - 2 - STAR_SIZE - STAR_RIGHT_PAD;
	}

	@Unique
	private int starY() {
		return getY() + getHeight() / 2 - STAR_SIZE / 2;
	}

	@Overwrite
	protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
		int x = getX() + 1;
		int y = getY() + 1;
		int width = getWidth() - 2;
		int height = getHeight() - 2;
		boolean hovered = isHoveredOrFocused();
		
		GuiStyle.roundedFill(context, x, y, width, height, 8, hovered ? GuiStyle.SURFACE_HOVER : GuiStyle.SURFACE);
		
		Identifier icon = entry.getIcon();
		int iconSize = icon != null ? height - 8 : 0;
		
		MutableComponent text = Component.literal(getTitle(entry));
		if(hovered) text = text.withStyle(ChatFormatting.UNDERLINE);
		
		context.enableScissor(x + 4, y + 4, x + width - STAR_SIZE - STAR_RIGHT_PAD - 8, y + height - 4);
		if(icon != null) context.blit(icon, x + 5, y + 4, x + 5 + iconSize, y + 4 + iconSize, 0.0f, 1.0f, 0.0f, 1.0f);
		context.text(font, text, x + 5 + iconSize + 6, y + height / 2 - font.lineHeight / 2, GuiStyle.TEXT);
		context.disableScissor();
		
		boolean favorite = WaylandCraft.instance != null && WaylandCraft.instance.isFavorite(entry.appId);
		int sx = starX();
		int sy = starY();
		context.blit(favorite ? STAR_FILLED : STAR, sx, sy, sx + STAR_SIZE, sy + STAR_SIZE, 0.0f, 1.0f, 0.0f, 1.0f);
	}

	@Overwrite
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		int sx = starX();
		int sy = starY();
		
		if(event.x() >= sx - 2 && event.x() <= sx + STAR_SIZE + 2
				&& event.y() >= sy - 4 && event.y() <= sy + STAR_SIZE + 4) {
			if(WaylandCraft.instance != null) WaylandCraft.instance.toggleFavorite(entry.appId);
			return;
		}
		
		launch();
	}
}
