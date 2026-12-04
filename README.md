# WaylandCraft Extras

A client-side add-on for **[WaylandCraft](https://github.com/EVV1E/waylandcraft)** — a Wayland compositor that runs inside Minecraft. Extras makes real application windows feel native: per-camera layouts, a smooth carry mode, a third-person editor, app-info tooltips, tabbed settings with a Fun section, and optional Mod Menu support.

[![Repository](https://img.shields.io/badge/GitHub-waylandcraft--extras-3b82f6)](https://github.com/vilka-mp3/waylandcraft-extras)
[![Release](https://img.shields.io/badge/release-v0.4.0-22c55e)](https://github.com/vilka-mp3/waylandcraft-extras/releases)
[![License: GPLv3](https://img.shields.io/badge/license-GPL--3.0-orange)](LICENSE)

| | |
| --- | --- |
| **Mod ID** | `waylandcraft_extras` |
| **Version** | 0.4.0 |
| **Minecraft** | 26.1.2 (Fabric) |
| **Base mod** | WaylandCraft 2.1.0 |
| **Authors** | vilka; WaylandCraft by EVV1E |
| **License** | GNU GPL v3 — see [LICENSE](LICENSE) |
| **Repository** | https://github.com/vilka-mp3/waylandcraft-extras |
| **Original mod** | https://github.com/EVV1E/waylandcraft |
| **Issues** | https://github.com/vilka-mp3/waylandcraft-extras/issues |

> This is an add-on, not a replacement for the base mod. Both jars are required: `waylandcraft-2.1.0.jar` **and** `waylandcraft-extras-0.4.0.jar`, plus Fabric API.

## Screenshot

![WaylandCraft Extras in game](docs/screenshots/showcase.png)

## Features

### Per-camera window layouts
Position and size are stored separately for three camera profiles: first person, third-person front (the "second person" view) and third-person back. Switching the camera restores each window to its saved place; a closed window forgets its size and position completely.

### X carry mode (pick up, drag, resize)
Hold **X** and click a window to pick it up. The window **stays exactly where it was** until you actually move — no snap when grabbing. After that it follows the camera smoothly, the wheel changes its size, **Ctrl + wheel** changes the distance (with a smooth slide animation), and **Alt + wheel** resizes the aimed window.

### M third-person window editor
Press **M** in third person: the world stays visible, windows can be dragged and resized with the mouse, and the HUD shows the current size and distance. The editor does not open in first person.

### App-info tooltips
Window items in the inventory show a vanilla-style tooltip with the application name, **CPU / RAM / GPU** usage, the window title (browser tab, Discord channel, …), the two dominant colours of the app icon and the add-on signature.

### Tabbed settings + Fun section
The settings screen has tabs: **General**, **First person**, **Third person** and **Fun**. General includes the English/Russian switch for the add-on's own texts, tooltip and animation toggles. Fun contains:

- **Arrows close applications** — an arrow hitting a window terminates that app;
- **Window tracers** — a coloured ribbon follows moving windows;
- **App colours for Inventory Particles** — the two dominant app colours are exposed to the Inventory Particles mod;
- **Orbit icons in front view (2nd person)** — in the front view the applications shrink into their inventory-style icons and slowly orbit around the player.

### Follow mode
Hover a window and press **R**: it smoothly follows the player; press **R** again to stop. Settings control the side, distance, screen-edge snapping and sizes. Dragging temporarily freezes following.

### Window manager (B) and app launcher (V)
The reworked manager adds **Kill**, **Face**, **Help** and **Alt+Q** keyboard capture without closing the screen. The launcher has All / Recent / Favourites, search and categories.

### Clipboard bridge and app profile isolation
The host clipboard (text, images, files) is bridged into the compositor, and apps are launched in a separate profile so Discord, Firefox and similar programs open inside the game even when running on the desktop.

## Requirements

- Linux **x86_64** with an active Wayland session.
- Minecraft **26.1.2**, Fabric Loader **0.20.1** (declares `>=0.19.2`), **Fabric API** (`0.155.3+26.1.2`).
- The base mod **WaylandCraft 2.1.0**.
- **Java 25**.
- System packages: `xkbcommon` (>= 1.11.0), `xkbcommon-tools` (`xkbcli`), and `xwayland-satellite` for X11 apps.

## Installation

1. Install Fabric Loader for Minecraft 26.1.2 and Fabric API.
2. Download WaylandCraft **2.1.0** from the [upstream project](https://github.com/EVV1E/waylandcraft).
3. Put into `mods/`:
   - `waylandcraft-2.1.0.jar`;
   - `waylandcraft-extras-0.4.0.jar`;
   - `fabric-api-...jar`.
4. Launch the game with Java 25.

## Default keybinds

| Key | Action |
| --- | --- |
| **B** | window manager |
| **V** | app launcher |
| **G** | keyboard capture |
| **ALT+Q** | hard capture (ESC reaches the window) |
| **X** (hold) | carry / drag a window |
| **R** | toggle follow mode |
| **M** | third-person window editor |

All keys can be rebound in *Options → Controls → Waylandcraft*.

## Building from source

JDK 25 and the compiled WaylandCraft fork next to the project are required. The Gradle wrapper is committed, so `./gradlew` is enough.

```sh
cd ../waylandcraft-kill && ./gradlew compileJava
cd ../waylandcraft-extras && ./gradlew build
```

Output: `build/libs/waylandcraft-extras-0.4.0.jar` and `-sources.jar`.

Mod Menu support is optional: with the Mod Menu jar available (local default or `-Pmodmenu_jar=/path/to/modmenu.jar`) the integration is compiled, otherwise it is skipped and the build still succeeds.

The add-on uses internal fields of WaylandCraft, which stock 2.1.0 does not expose: `widenWaylandCraftApi` runs `tools/widen_classes.py` into `build/wc-api` (compile-only, never shipped). The fork path defaults to `../waylandcraft-kill` (`-Pwc_fork_dir=...` to override).

The native library (`src/main/resources/libwaylandcraft-extras-linux-x86_64.so`) is intentionally tracked in git: it is a shipped artifact so the add-on can be built without Rust.

Release assets (jar + sources jar + source zip) are assembled by `./scripts/release.sh` into `dist/`.

## Contributing

See **[CONTRIBUTING.md](CONTRIBUTING.md)** for the full guide. In short:

1. Fork the repository and create a branch for a single logical change.
2. Build with JDK 25 and a compiled WaylandCraft fork in `../waylandcraft-kill` (or `-Pwc_fork_dir=...`), then run `./gradlew build`.
3. Test the change in game on Linux + Wayland and include the Minecraft/Fabric/base-mod versions and `logs/latest.log` in the pull request.
4. One PR — one change. No jar files, secrets or tokens. Keep the GPLv3 license and the WaylandCraft credits (© EVV1E).

## License and credits

Distributed under the **GNU GPL v3** (see [LICENSE](LICENSE)), like the base WaylandCraft (© EVV1E). This is a derivative work of [WaylandCraft](https://github.com/EVV1E/waylandcraft): keep the license, the copyright notices and make the source available when distributing. Add-on author: vilka. Base mod author and original project: EVV1E.
