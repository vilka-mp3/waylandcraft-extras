# WaylandCraft Extras

A client-side add-on for **[WaylandCraft](https://github.com/EVV1E/waylandcraft)** — a Wayland compositor that runs inside Minecraft. Extras improves day-to-day window handling: per-camera window layouts, a follow mode, a third-person window editor, a cleaner window manager, an app launcher with favourites, a host clipboard bridge, app profile isolation, sectioned settings with a Russian/English switch and optional Mod Menu integration.

| | |
| --- | --- |
| **Mod ID** | `waylandcraft_extras` |
| **Version** | 0.3.0 |
| **Minecraft** | 26.1.2 (Fabric) |
| **Base mod** | WaylandCraft 2.1.0 |
| **Authors** | vilka; WaylandCraft by EVV1E |
| **License** | GNU GPL v3 — see [LICENSE](LICENSE) |

> This is an add-on, not a replacement for the base mod. Both jars are required: `waylandcraft-2.1.0.jar` **and** `waylandcraft-extras-0.3.0.jar`, plus Fabric API.

## Features

### Per-camera window layouts

Window position and size are stored separately for three camera profiles:

1. first person;
2. third-person front (the "second person" view);
3. third-person back.

Switching the camera restores the windows to their saved places. The old single layout is migrated into the new profiles the first time a window is saved.

### Follow mode

Hover a window and press **R** to make it smoothly follow the player. Press **R** on the window again to stop following it; press **R** with no window hovered to release all follow windows. Settings control the follow side (`right` / `left` / `behind`), distance, third-person and front-view scale, screen-edge snapping and follow-grid parameters. Dragging temporarily freezes following; releasing the window pins it in the new place.

### X carry mode (pick up, drag, resize)

Hold **X** to pick up the window under the cursor and carry it around; the left mouse button rotates the window while carried. The mouse wheel changes the window size and **Ctrl + wheel** changes the distance from the camera (manual follow offset); **Alt + wheel** resizes the aimed window. This works together with the follow mode and with the third-person editor.

### M third-person window editor

Press **M** to open a dedicated move mode: the world stays visible, windows can be dragged with the mouse and resized. Each window remembers its position for the current camera profile. The editor does not open in first person. Mouse wheel changes size, **Ctrl + wheel** changes distance.

### Window manager (**B**)

The reworked window manager adds:

- **Kill** — terminate the application of the selected window;
- **Face** — make a window always face the player;
- **Help** — in-game help screen;
- **Alt+Q** capture mode — keyboard capture without closing the screen, so ESC reaches the focused window; fullscreen windows also take the whole screen;
- hide, pin and "give window as item" actions.

**Alt+Q crash fix:** the keyboard-capture overlay no longer crashes the client when capture mode is toggled with **Alt+Q**.

### App launcher (**V**)

**All / Recent / Favourites** modes, a star to add an app to favourites, a recently launched list, search and categories.

### Settings screen and Mod Menu

Settings are grouped into **General**, **First person** and **Third person** sections. The add-on's own texts can be switched between English and Russian (General → **Russian language**); the base mod still follows the normal Minecraft language setting. When the optional Mod Menu jar is available at build time, Mod Menu shows a **Settings** button that opens the WaylandCraft settings screen; without Mod Menu the add-on builds and works the same.

### Clipboard bridge

The host system clipboard (text, images, files) is bridged into the internal compositor. Content copied on the desktop — a screenshot, for example — can be pasted inside an app window with **Ctrl+V**.

### App profile isolation

Apps are launched in a separate profile/environment, so Discord, Firefox and similar programs open inside the game even when their desktop instances are already running.

### Custom native library

The jar ships `libwaylandcraft-extras-linux-x86_64.so`, a patched build of the base mod's native library. It is a superset of the base library: all base entry points plus the additions this add-on needs (toplevel client pid, safer event dispatch, app profile isolation). It is loaded instead of the base mod's library so both mods share one compositor state.

## Requirements

- Linux **x86_64** (AMD64) with an active Wayland session.
- Minecraft **26.1.2** with Fabric Loader **0.20.1** (the mod declares a minimum of 0.19.2).
- **Fabric API** (built against `0.155.3+26.1.2`).
- The base mod **WaylandCraft 2.1.0**.
- **Java 25**.
- Base-mod system dependencies: `xkbcommon` (>= 1.11.0), `xkbcommon-tools` (`xkbcli`) and, for X11 apps, `xwayland-satellite`. See the base mod's README for details.

> The native library is built for Linux x86_64 only. On other architectures the add-on still loads but falls back to the base mod's native library; features that need native changes will be unavailable.

## Installation

1. Install Fabric Loader for Minecraft 26.1.2 and Fabric API.
2. Download the base mod WaylandCraft **2.1.0** from the [upstream project](https://github.com/EVV1E/waylandcraft).
3. Put these files into the `mods/` folder:
   - `waylandcraft-2.1.0.jar` — the base mod;
   - `waylandcraft-extras-0.3.0.jar` — this add-on;
   - `fabric-api-...jar`.
4. Launch the game with Java 25.

No separate native library installation is needed: it is already inside the jar and replaces the base mod's library at load time.

## Default keybinds

| Key | Action |
| --- | --- |
| **B** | window manager |
| **V** | app launcher |
| **G** | keyboard capture |
| **ALT+Q** | hard capture (ESC goes to the window) |
| **X** (hold) | carry / drag a window |
| **R** | toggle follow mode |
| **M** | third-person window move editor |

All keys can be rebound in *Options → Controls → Waylandcraft*.

## Building from source

You need **JDK 25** and the sources of the WaylandCraft fork next to this project. The Gradle wrapper is committed (`gradle/wrapper/gradle-wrapper.jar`), so `./gradlew` is enough — no system Gradle is required.

```sh
# 1. Compile the base-mod fork (only its class files are needed)
cd ../waylandcraft-kill
./gradlew compileJava

# 2. Build the add-on
cd ../waylandcraft-extras
./gradlew build
```

Output: `build/libs/waylandcraft-extras-0.3.0.jar` and `build/libs/waylandcraft-extras-0.3.0-sources.jar` (the version comes from `gradle.properties`).

Mod Menu support is optional: if the Mod Menu jar is found (a local default location or `-Pmodmenu_jar=/path/to/modmenu.jar`), the integration class is compiled; otherwise it is excluded and the build still succeeds.

The add-on uses internal fields and methods of WaylandCraft, which stock 2.1.0 does not expose. The `widenWaylandCraftApi` task runs `tools/widen_classes.py`, makes the base mod's classes public and places them in `build/wc-api`; those classes are `compileOnly` and never end up in the jar. The fork path defaults to `../waylandcraft-kill` and can be overridden with `-Pwc_fork_dir=/path/to/fork`.

The native library is built from the fork's Rust sources (`native/`, `cargo build`) and committed as `src/main/resources/libwaylandcraft-extras-linux-x86_64.so`. **The file is intentionally tracked in git**: it is a shipped artifact that is packaged into the jar, which lets people build the add-on without Rust. Rebuild it only when the fork's native code changes.

To assemble release assets (jar + sources jar + source zip) in `dist/`, run:

```sh
./scripts/release.sh
```

## License and credits

The project is distributed under the **GNU GPL v3** (full text in [LICENSE](LICENSE)), like the base WaylandCraft (© EVV1E). The add-on is a derivative work of [WaylandCraft](https://github.com/EVV1E/waylandcraft): keep the license, the copyright notices and make the source available when distributing. Add-on author: vilka. Base mod author and original project: EVV1E.

## Community

Discord: <будет добавлено>

Publishing instructions (private GitHub repository, releases, GPLv3 notes) are in **[docs/PUBLISH.md](docs/PUBLISH.md)**.

---

## Русский (кратко)

**WaylandCraft Extras** — клиентское дополнение к [WaylandCraft](https://github.com/EVV1E/waylandcraft). Что добавляет:

- раскладки окон отдельно для первого лица, вида спереди («второе лицо») и третьего лица;
- режим следования (**R**), перенос окна с изменением размера и дистанции (**X**), редактор перемещения от третьего лица (**M**);
- улучшенный менеджер окон (**B**) с кнопкой **Kill**, поворотом **Face**, справкой и захватом клавиатуры **Alt+Q** без краша;
- лаунчер приложений (**V**) с избранным и недавними, мост системного буфера обмена, изоляцию профиля;
- настройки с разделами General / First person / Third person и переключателем русский/английский для текстов дополнения, опциональную интеграцию с Mod Menu;
- собственную нативную библиотеку (Linux x86_64), которая подменяет библиотеку базового мода.

**Требования:** Linux x86_64 с Wayland, Minecraft 26.1.2, Fabric Loader 0.20.1, Fabric API, WaylandCraft 2.1.0, Java 25. Установка: положите `waylandcraft-2.1.0.jar` и `waylandcraft-extras-0.3.0.jar` в `mods/`.

**Сборка:** нужны JDK 25 и скомпилированный форк WaylandCraft в `../waylandcraft-kill` (или `-Pwc_fork_dir=/путь/к/форку`), затем `./gradlew build`.

**Лицензия:** GNU GPL v3. Автор дополнения — vilka; WaylandCraft © EVV1E. Инструкция по публикации — [docs/PUBLISH.md](docs/PUBLISH.md).

Discord: <будет добавлено>
