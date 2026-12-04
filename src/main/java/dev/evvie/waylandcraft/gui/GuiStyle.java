package dev.evvie.waylandcraft.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/* Small Material-like style helpers: rounded surfaces and accents for the mod GUI.
 * Only plain rectangles are used for drawing, so vanilla widgets (buttons, edit boxes,
 * scrollbars) keep their textures and stay compatible with resource packs.
 */
public final class GuiStyle {
	
	public static final int SURFACE = ARGB.color(0xD8, 0x14, 0x16, 0x1C);
	public static final int SURFACE_HOVER = ARGB.color(0xE8, 0x22, 0x26, 0x30);
	public static final int ACCENT = ARGB.color(0xFF, 0x8A, 0xB4, 0xFF);
	public static final int OUTLINE = ARGB.color(0x66, 0xFF, 0xFF, 0xFF);
	public static final int TEXT = ARGB.color(0xFF, 0xEE, 0xEE, 0xEE);
	public static final int TEXT_DIM = ARGB.color(0xB0, 0xC8, 0xCA, 0xD2);
	
	private GuiStyle() {}
	
	public static void roundedFill(GuiGraphicsExtractor context, int x, int y, int width, int height, int radius, int color) {
		if(width <= 0 || height <= 0) return;
		int r = Math.min(radius, Math.min(width, height) / 2);
		
		for(int row = 0; row < height; row++) {
			int inset = 0;
			if(row < r) {
				int dy = r - row;
				inset = r - (int) Math.sqrt(Math.max(0, r * r - dy * dy));
			}
			else if(row >= height - r) {
				int dy = row - (height - r - 1);
				inset = r - (int) Math.sqrt(Math.max(0, r * r - dy * dy));
			}
			
			context.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
		}
	}
	
	public static void roundedOutline(GuiGraphicsExtractor context, int x, int y, int width, int height, int radius, int color) {
		roundedFill(context, x, y, width, height, radius, color);
		int inset = 1;
		roundedFill(context, x + inset, y + inset, width - inset * 2, height - inset * 2, Math.max(0, radius - 1), SURFACE);
	}
	
	public static void roundedBorder(GuiGraphicsExtractor context, int x, int y, int width, int height, int radius, int color) {
		int r = Math.min(radius, Math.min(width, height) / 2);
		int steps = 5;
		
		for(int i = 0; i <= steps; i++) {
			double t = (Math.PI / 2.0) * i / steps;
			
			// corners
			int[][] corners = new int[][] {
				{ x + r - (int) (Math.cos(t) * r), y + r - (int) (Math.sin(t) * r) },
				{ x + width - r + (int) (Math.sin(t) * r) - 1, y + r - (int) (Math.cos(t) * r) },
				{ x + width - r + (int) (Math.cos(t) * r) - 1, y + height - r + (int) (Math.sin(t) * r) - 1 },
				{ x + r - (int) (Math.sin(t) * r), y + height - r + (int) (Math.cos(t) * r) - 1 },
			};
			for(int[] c : corners) {
				context.fill(c[0], c[1], c[0] + 1, c[1] + 1, color);
			}
		}
		
		context.fill(x + r, y, x + width - r, y + 1, color);
		context.fill(x + r, y + height - 1, x + width - r, y + height, color);
		context.fill(x, y + r, x + 1, y + height - r, color);
		context.fill(x + width - 1, y + r, x + width, y + height - r, color);
	}
	
	public static void panel(GuiGraphicsExtractor context, int x, int y, int width, int height) {
		roundedFill(context, x, y, width, height, 8, SURFACE);
		roundedFill(context, x, y + height - 1, width, 1, 0, OUTLINE);
	}
	
	public static void accentLine(GuiGraphicsExtractor context, int x, int y, int width) {
		context.fill(x, y, x + width, y + 2, ACCENT);
	}
	
}
