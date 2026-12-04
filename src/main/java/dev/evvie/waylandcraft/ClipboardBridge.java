package dev.evvie.waylandcraft;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/* Bridges the host Wayland clipboard into the in-game compositor.
 *
 * The Minecraft process runs on the host compositor, so `wl-paste` can read the
 * host clipboard (text, images, files). The same data is pushed into the inner
 * compositor with `wl-copy` bound to the compositor's socket. This is what makes
 * Ctrl+V work inside in-game apps after a screenshot (Win+Shift+S) or a copy on
 * the desktop.
 */
public class ClipboardBridge {
	
	private static final String[] MIME_PRIORITY = {
		"image/png",
		"image/jpeg",
		"text/plain;charset=utf-8",
		"text/plain",
		"text/html",
		"text/uri-list"
	};
	
	private final WaylandCraft wlc;
	private Thread worker;
	private volatile boolean running = false;
	private String lastFingerprint = "";
	private String hostDisplay = "";
	
	public ClipboardBridge(WaylandCraft wlc) {
		this.wlc = wlc;
	}
	
	public void start() {
		if(running) return;
		running = true;
		
		hostDisplay = System.getenv("WAYLAND_DISPLAY");
		if(hostDisplay == null || hostDisplay.isEmpty()) hostDisplay = "wayland-1";
		
		worker = new Thread(this::loop, "waylandcraft-clipboard");
		worker.setDaemon(true);
		worker.start();
	}
	
	public void stop() {
		running = false;
		if(worker != null) worker.interrupt();
	}
	
	private void loop() {
		while(running) {
			try {
				syncOnce();
			}
			catch(Exception ignored) {
				// Clipboard is best-effort
			}
			
			try {
				Thread.sleep(1500L);
			}
			catch(InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			}
		}
	}
	
	private void syncOnce() throws Exception {
		if(!running || wlc.bridge == null || !wlc.bridge.isActive()) return;
		if(wlc.waylandSocket == null || wlc.waylandSocket.isEmpty()) return;
		
		List<String> types = runForLines(hostDisplay, "wl-paste", "--list-types");
		String mime = chooseMime(types);
		if(mime == null) return;
		
		byte[] data = runForBytes(hostDisplay, "wl-paste", "--type", mime);
		if(data.length == 0) return;
		if(mime.startsWith("image/") && data.length > 12 * 1024 * 1024) return;
		
		String fingerprint = mime + ":" + sha256(data);
		if(fingerprint.equals(lastFingerprint)) return;
		
		copyIntoInner(mime, data);
		lastFingerprint = fingerprint;
	}
	
	private static String chooseMime(List<String> types) {
		for(String candidate : MIME_PRIORITY) {
			for(String offered : types) {
				if(offered.equalsIgnoreCase(candidate)) return offered;
			}
		}
		return null;
	}
	
	private void copyIntoInner(String mime, byte[] data) throws Exception {
		List<String> command = new ArrayList<>();
		command.add("wl-copy");
		command.add("--type");
		command.add(mime);
		
		ProcessBuilder builder = new ProcessBuilder(command);
		builder.environment().put("WAYLAND_DISPLAY", wlc.waylandSocket);
		Process process = builder.start();
		
		try(OutputStream out = process.getOutputStream()) {
			out.write(data);
		}
	}
	
	private List<String> runForLines(String display, String... command) throws Exception {
		byte[] bytes = runForBytes(display, command);
		String text = new String(bytes, StandardCharsets.UTF_8);
		List<String> lines = new ArrayList<>();
		for(String line : text.split("\n")) {
			String trimmed = line.trim();
			if(!trimmed.isEmpty()) lines.add(trimmed);
		}
		return lines;
	}
	
	private byte[] runForBytes(String display, String... command) throws Exception {
		ProcessBuilder builder = new ProcessBuilder(command);
		builder.environment().put("WAYLAND_DISPLAY", display);
		builder.redirectErrorStream(false);
		Process process = builder.start();
		
		ByteArrayOutputStream buffer = new ByteArrayOutputStream();
		try(InputStream in = process.getInputStream()) {
			byte[] chunk = new byte[8192];
			int read;
			while((read = in.read(chunk)) >= 0) {
				buffer.write(chunk, 0, read);
			}
		}
		process.waitFor();
		return buffer.toByteArray();
	}
	
	private static String sha256(byte[] data) throws Exception {
		MessageDigest digest = MessageDigest.getInstance("SHA-256");
		byte[] hash = digest.digest(data);
		StringBuilder sb = new StringBuilder();
		for(byte b : hash) sb.append(String.format(Locale.ROOT, "%02x", b));
		return sb.toString();
	}
	
}
