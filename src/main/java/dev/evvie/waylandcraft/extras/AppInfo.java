package dev.evvie.waylandcraft.extras;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import dev.evvie.waylandcraft.WaylandCraft;
import dev.evvie.waylandcraft.bridge.WLCToplevel;
import dev.evvie.waylandcraft.desktop.DesktopEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/* Per-application information used by the tooltips and by the window features:
 * CPU/RAM usage from /proc, the two dominant colours of the application icon and
 * the window title (browser tab, Discord channel, ...).
 */
public final class AppInfo {

	private static final Map<String, int[]> COLOR_CACHE = new HashMap<>();
	private static final Map<Integer, CpuSample> CPU_CACHE = new HashMap<>();
	private static volatile Double gpuLoad = null;
	private static volatile long gpuUpdatedAt = 0L;
	private static Thread gpuThread;

	private AppInfo() {}

	public static final class CpuSample {
		long lastJiffies;
		long lastNanos;
		int percent;
	}

	public static String appName(String appId) {
		try {
			DesktopEntry entry = WaylandCraft.instance.xdgManager.forAppId(appId);
			if(entry != null && entry.name != null) return entry.name;
		}
		catch(Throwable ignored) {}
		if(appId == null) return "?";
		int dot = appId.lastIndexOf('.');
		return dot >= 0 && dot < appId.length() - 1 ? appId.substring(dot + 1) : appId;
	}

	public static String title(WLCToplevel toplevel) {
		if(toplevel == null || toplevel.title == null) return "";
		return toplevel.title.trim();
	}

	public static int pidOf(WLCToplevel toplevel) {
		try {
			if(WaylandCraft.instance != null && WaylandCraft.instance.bridge != null && toplevel != null) {
				return WaylandCraft.instance.bridge.getToplevelClientPid(toplevel);
			}
		}
		catch(Throwable ignored) {}
		return -1;
	}

	/** Two dominant colours of the application icon (0xAARRGGBB), or null. */
	public static int[] colorsFor(String appId) {
		if(appId == null || appId.isEmpty()) return null;
		synchronized(COLOR_CACHE) {
			if(COLOR_CACHE.containsKey(appId)) return COLOR_CACHE.get(appId);
		}
		int[] colors = loadColors(appId);
		synchronized(COLOR_CACHE) {
			COLOR_CACHE.put(appId, colors);
		}
		return colors;
	}

	private static int[] loadColors(String appId) {
		try {
			String path = iconPath(appId);
			if(path == null) return null;
			if(!(path.endsWith(".png") || path.endsWith(".PNG"))) return null;
			java.awt.image.BufferedImage image = ImageIO.read(new File(path));
			if(image == null) return null;

			// Collect the most frequent non-transparent colours, quantised to a small palette
			HashMap<Integer, Integer> buckets = new HashMap<>();
			int step = Math.max(1, Math.min(image.getWidth(), image.getHeight()) / 48);
			for(int y = 0; y < image.getHeight(); y += step) {
				for(int x = 0; x < image.getWidth(); x += step) {
					int argb = image.getRGB(x, y);
					int alpha = (argb >>> 24) & 0xFF;
					if(alpha < 160) continue;
					int r = (argb >>> 16) & 0xFF;
					int g = (argb >>> 8) & 0xFF;
					int b = argb & 0xFF;
					// Skip almost-white and almost-black pixels: they are usually backgrounds
					int max = Math.max(r, Math.max(g, b));
					int min = Math.min(r, Math.min(g, b));
					if(max - min < 18) continue;
					int key = (r / 32) << 10 | (g / 32) << 5 | (b / 32);
					buckets.merge(key, 1, Integer::sum);
				}
			}
			if(buckets.isEmpty()) return null;
			List<Map.Entry<Integer, Integer>> sorted = buckets.entrySet().stream()
					.sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
					.limit(6)
					.toList();

			java.util.ArrayList<Integer> picked = new java.util.ArrayList<>();
			for(Map.Entry<Integer, Integer> entry : sorted) {
				int key = entry.getKey();
				int r = ((key >> 10) & 31) * 8 + 4;
				int g = ((key >> 5) & 31) * 8 + 4;
				int b = (key & 31) * 8 + 4;
				int color = 0xFF000000 | r << 16 | g << 8 | b;
				boolean distinct = true;
				for(int other : picked) {
					int dr = Math.abs(((color >> 16) & 0xFF) - ((other >> 16) & 0xFF));
					int dg = Math.abs(((color >> 8) & 0xFF) - ((other >> 8) & 0xFF));
					int db = Math.abs((color & 0xFF) - (other & 0xFF));
					if(dr + dg + db < 90) distinct = false;
				}
				if(distinct) picked.add(color);
				if(picked.size() >= 2) break;
			}
			if(picked.isEmpty()) return null;
			if(picked.size() == 1) picked.add(lighten(picked.get(0)));
			return new int[] { picked.get(0), picked.get(1) };
		}
		catch(Throwable ignored) {
			return null;
		}
	}

	private static int lighten(int color) {
		int r = Math.min(255, ((color >> 16) & 0xFF) + 70);
		int g = Math.min(255, ((color >> 8) & 0xFF) + 70);
		int b = Math.min(255, (color & 0xFF) + 70);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private static String iconPath(String appId) {
		try {
			DesktopEntry entry = WaylandCraft.instance.xdgManager.forAppId(appId);
			if(entry == null) return null;
			java.lang.reflect.Field iconField = DesktopEntry.class.getDeclaredField("icon");
			iconField.setAccessible(true);
			Object icon = iconField.get(entry);
			if(icon == null) return null;
			java.lang.reflect.Field pathField = icon.getClass().getDeclaredField("path");
			pathField.setAccessible(true);
			Object path = pathField.get(icon);
			return path == null ? null : path.toString();
		}
		catch(Throwable ignored) {
			return null;
		}
	}

	/** CPU usage in percent (sampled over time, refreshed at most once per second). */
	public static int cpuPercent(int pid) {
		if(pid <= 0) return 0;
		try {
			long jiffies = readJiffies(pid);
			if(jiffies < 0) return -1;
			long now = System.nanoTime();
			CpuSample sample = CPU_CACHE.computeIfAbsent(pid, p -> new CpuSample());
			if(sample.lastNanos == 0L) {
				sample.lastJiffies = jiffies;
				sample.lastNanos = now;
				return 0;
			}
			double seconds = (now - sample.lastNanos) / 1.0e9;
			if(seconds < 0.5) return sample.percent;
			long ticks = jiffies - sample.lastJiffies;
			// Linux reports 100 clock ticks per second
			double percent = ticks / 100.0 / seconds * 100.0;
			sample.lastJiffies = jiffies;
			sample.lastNanos = now;
			sample.percent = (int) Math.round(Math.clamp(percent, 0.0, 100.0 * 32));
			return sample.percent;
		}
		catch(Throwable ignored) {
			return -1;
		}
	}

	private static long readJiffies(int pid) {
		try {
			java.nio.file.Path stat = java.nio.file.Path.of("/proc", Integer.toString(pid), "stat");
			if(!Files.isReadable(stat)) return -1;
			String text = Files.readString(stat);
			int close = text.lastIndexOf(')');
			if(close < 0) return -1;
			String[] parts = text.substring(close + 2).trim().split("\\s+");
			// After the command name: state is index 0, utime is 11, stime is 12
			if(parts.length < 13) return -1;
			return Long.parseLong(parts[11]) + Long.parseLong(parts[12]);
		}
		catch(Throwable ignored) {
			return -1;
		}
	}

	/** Resident memory of the process in megabytes, or -1. */
	public static long ramMb(int pid) {
		if(pid <= 0) return -1;
		try {
			for(String line : Files.readAllLines(java.nio.file.Path.of("/proc", Integer.toString(pid), "status"))) {
				if(line.startsWith("VmRSS:")) {
					String digits = line.replaceAll("[^0-9]", "");
					if(digits.isEmpty()) return -1;
					return Long.parseLong(digits) / 1024L;
				}
			}
		}
		catch(Throwable ignored) {}
		return -1;
	}

	/** System-wide GPU utilisation in percent, sampled in a background thread (or -1). */
	public static double gpuLoad() {
		Double cached = gpuLoad;
		if(cached != null && System.currentTimeMillis() - gpuUpdatedAt < 4000L) return cached;
		startGpuThread();
		return cached == null ? -1.0 : cached;
	}

	private static synchronized void startGpuThread() {
		if(gpuThread != null && gpuThread.isAlive()) return;
		gpuThread = new Thread(() -> {
			while(true) {
				try {
					Double value = queryGpu();
					if(value != null) {
						gpuLoad = value;
						gpuUpdatedAt = System.currentTimeMillis();
					}
					Thread.sleep(3000L);
				}
				catch(InterruptedException e) {
					return;
				}
				catch(Throwable ignored) {}
			}
		}, "waylandcraft-extras-gpu");
		gpuThread.setDaemon(true);
		gpuThread.start();
	}

	private static Double queryGpu() {
		try {
			ProcessBuilder builder = new ProcessBuilder("nvidia-smi", "--query-gpu=utilization.gpu", "--format=csv,noheader,nounits");
			builder.redirectErrorStream(true);
			Process process = builder.start();
			try(BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
				String first = reader.readLine();
				process.waitFor(1500, TimeUnit.MILLISECONDS);
				if(first == null) return null;
				return Double.parseDouble(first.trim());
			}
		}
		catch(Throwable ignored) {
			return null;
		}
	}

	public static void appendTooltip(ItemStack stack, List<Component> lines) {
		WLCToplevel toplevel = WaylandCraft.getToplevel(stack);
		if(toplevel == null || !toplevel.isAlive()) return;

		String appId = toplevel.appID;
		int pid = pidOf(toplevel);
		int cpu = pid > 0 ? cpuPercent(pid) : -1;
		long ram = pid > 0 ? ramMb(pid) : -1;
		double gpu = gpuLoad();

		lines.add(Component.literal(ExtrasLang.tr("Application: ", "Приложение: ") + appName(appId)).withStyle(ChatFormatting.GRAY));

		StringBuilder stats = new StringBuilder();
		stats.append("CPU: ").append(cpu >= 0 ? cpu + "%" : "n/a");
		stats.append("  ").append(ExtrasLang.tr("RAM: ", "ОЗУ: ")).append(ram >= 0 ? ram + " MB" : "n/a");
		stats.append("  GPU: ").append(gpu >= 0 ? Math.round(gpu) + "%" : "n/a");
		lines.add(Component.literal(stats.toString()).withStyle(ChatFormatting.DARK_GRAY));

		String title = title(toplevel);
		if(!title.isEmpty() && !title.equalsIgnoreCase(appName(appId))) {
			String shortened = title.length() > 64 ? title.substring(0, 61) + "..." : title;
			lines.add(Component.literal(shortened).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		}

		int[] colors = colorsFor(appId);
		if(colors != null) {
			Component swatch = Component.literal("\u2588\u2588").withStyle(style -> style.withColor(colors[0] & 0xFFFFFF))
					.append(Component.literal("\u2588\u2588").withStyle(style -> style.withColor(colors[1] & 0xFFFFFF)))
					.append(Component.literal("  " + ExtrasLang.tr("app colours", "цвета приложения")).withStyle(ChatFormatting.DARK_GRAY));
			lines.add(swatch);
		}

		if(toplevel instanceof WLCToplevel) {
			lines.add(Component.literal(ExtrasLang.tr("Window • WaylandCraft Extras", "Окно • WaylandCraft Extras")).withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
