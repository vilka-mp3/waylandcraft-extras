# WaylandCraft Extras

A client-side add-on for **[WaylandCraft](https://github.com/EVV1E/waylandcraft)** — a Wayland compositor that runs inside Minecraft. Extras makes real application windows feel native: per-camera layouts, a smooth carry mode, a third-person editor, app-info tooltips, tabbed settings with a Fun section, and optional Mod Menu support.

[![Repository](https://img.shields.io/badge/GitHub-waylandcraft--extras-3b82f6)](https://github.com/vilka-mp3/waylandcraft-extras)
[![Release](https://img.shields.io/badge/release-v0.4.3-22c55e)](https://github.com/vilka-mp3/waylandcraft-extras/releases)
[![License: GPLv3](https://img.shields.io/badge/license-GPL--3.0-orange)](LICENSE)

| | |
| --- | --- |
| **Mod ID** | `waylandcraft_extras` |
| **Version** | 0.4.3 |
| **Minecraft** | 26.1.2 (Fabric) |
| **Base mod** | WaylandCraft 2.1.0 |
| **Authors** | vilka; WaylandCraft by EVV1E |
| **License** | GNU GPL v3 — see [LICENSE](LICENSE) |
| **Repository** | https://github.com/vilka-mp3/waylandcraft-extras |
| **Original mod** | https://github.com/EVV1E/waylandcraft |
| **Issues** | https://github.com/vilka-mp3/waylandcraft-extras/issues |

> This is an add-on, not a replacement for the base mod. Both jars are required: `waylandcraft-2.1.0.jar` **and** `waylandcraft-extras-0.4.3.jar`, plus Fabric API.

## Screenshot

![WaylandCraft Extras in game](docs/screenshots/showcase.png)

## Features

### Per-camera window layouts
Position and size are stored separately for three camera profiles: first person, third-person front (the "second person" view) and third-person back. Switching the camera restores each window to its saved place; a closed window forgets its size and position completely.

### X carry mode (pick up, drag, resize)
Hold **X** and click a window to pick it up. The window **stays exactly where it was** until you actually move — no snap when grabbing. After that it follows the camera smoothly, the wheel changes its size (smoothly animated), **Ctrl + wheel** changes the distance (with a smooth slide animation), and **Alt + wheel** resizes the aimed window.

### M third-person window editor
Press **M** in third person: the world stays visible, windows can be dragged and resized with the mouse, and the HUD shows the current size and distance. The editor does not open in first person.

### App-info tooltips
Window items in the inventory show a compact tooltip: the application name, one **CPU / RAM / GPU** line, the window title (browser tab, Discord channel, …) when it differs from the app name, and the two dominant colours of the app icon.

### Tabbed settings + Fun section
The settings screen has tabs: **General**, **First person**, **Third person** and **Fun**. General includes the English/Russian switch for the add-on's own texts, tooltip and animation toggles. Fun contains:

- **Arrows close applications** — an arrow hitting a window terminates that app;
- **Window tracers** — a coloured ribbon follows moving windows;
- **App colours for Inventory Particles** — the two dominant app colours are exposed to the Inventory Particles mod;
- **Orbit icons in front view (2nd person)** — in the front view the applications that follow the player (**R**) shrink into their inventory-style icons that float around the player; the other windows stay normal. Icon size, pattern (ring, spiral, grid, sphere) and colour palette are configurable; the orbit has its own memory and never moves the real windows.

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
   - `waylandcraft-extras-0.4.3.jar`;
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

Output: `build/libs/waylandcraft-extras-0.4.3.jar` and `-sources.jar`.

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

---

## Гайд на русском

**WaylandCraft Extras** — клиентское дополнение к [WaylandCraft](https://github.com/EVV1E/waylandcraft): настоящие окна приложений внутри Minecraft с удобным управлением.

### Установка

1. Minecraft **26.1.2** + Fabric Loader **0.20.1** + Fabric API.
2. Скачай базовый мод **WaylandCraft 2.1.0** из [оригинального репозитория](https://github.com/EVV1E/waylandcraft).
3. В папку `mods/` положи:
   - `waylandcraft-2.1.0.jar` — базовый мод;
   - `waylandcraft-extras-0.4.3.jar` — это дополнение;
   - `fabric-api-...jar`.
4. Запускай игру на **Java 25**.

Мод по умолчанию **на английском**. Русский включается в настройках: **General → Russian language**, затем переоткрой настройки. Базовый мод при этом следует обычной настройке языка Minecraft.

### Управление

| Клавиша | Действие |
| --- | --- |
| **B** | менеджер окон |
| **V** | лаунчер приложений |
| **G** | захват клавиатуры |
| **ALT+Q** | жёсткий захват (ESC уходит в окно приложения) |
| **X** (держать) | взять и перетаскивать окно |
| **R** | вкл/выкл следование за игроком |
| **M** | редактор перемещения окон от 3-го лица |

Все клавиши переназначаются в *Настройки → Управление → Waylandcraft*.

### Как это работает

- **Раскладки по камерам.** Позиция и размер окон запоминаются отдельно для 1-го лица, вида спереди («2-е лицо») и 3-го лица. Закрытое окно забывает свой размер и место.
- **Переноска (X).** Взял окно — оно стоит на месте, пока ты не двинешься. Дальше плавно летит за камерой: колесо — размер (тоже с плавной анимацией), **Ctrl+колесо** — дистанция (с анимацией), **Alt+колесо** — размер окна под прицелом.
- **Редактор (M).** В 3-м лице таскай окна мышью, тяни за край — размер, колесо — размер, **Ctrl+колесо** — дистанция. Внизу HUD показывает размер и дистанцию.
- **Следование (R).** Окно плавно летит рядом с игроком; настройки — сторона, дистанция, прижатие к краю экрана.
- **Менеджер окон (B).** Кнопки **Убить** (завершить приложение), **Ко мне** (повернуть к игроку), справка, скрытие/закрепление, выдача окна предметом.
- **Лаунчер (V).** Все / Недавние / Избранные, поиск, категории, звёздочка для избранного.
- **Тултипы.** Наведись на предмет-окно в инвентаре: имя приложения, одна строка **ЦП / ОЗУ / ГП**, заголовок окна (вкладка браузера, канал Discord) и две цветные плашки палитры иконки — без отладочных Handle/Owner.
- **Настройки вкладками:** Общие, 1-е лицо, 3-е лицо, Fun.
- **Fun:** стрелы закрывают приложения; трейсеры (лента за движущимися окнами); цвета приложения для мода Inventory Particles; орбита иконок в виде спереди — в орбиту попадают только окна, которые следуют за игроком (**R**), остальные остаются обычными окнами (без белой обводки). У орбиты свои настройки: размер иконок (%), узор (1 кольцо, 2 спираль, 3 сетка, 4 сфера) и палитра (0 обычные, 1 радуга, 2 океан, 3 закат, 4 лес, 5 моно).

### Сборка из исходников

Нужны JDK 25 и скомпилированный форк WaylandCraft в соседней папке:

```sh
cd ../waylandcraft-kill && ./gradlew compileJava
cd ../waylandcraft-extras && ./gradlew build
```

Готовый jar: `build/libs/waylandcraft-extras-0.4.3.jar`. Mod Menu подключается опционально (`-Pmodmenu_jar=...`). Нативная библиотека уже лежит в jar. Релизные файлы собираются скриптом `./scripts/release.sh` в папку `dist/`.

### Ссылки

- **Репозиторий:** https://github.com/vilka-mp3/waylandcraft-extras
- **Оригинальный WaylandCraft:** https://github.com/EVV1E/waylandcraft
- **Релизы:** https://github.com/vilka-mp3/waylandcraft-extras/releases
- **Проблемы:** https://github.com/vilka-mp3/waylandcraft-extras/issues

### Лицензия

**GNU GPL v3** (см. [LICENSE](LICENSE)) — как и у базового WaylandCraft (© EVV1E). При распространении сохраняй лицензию, копирайты и доступность исходников. Автор дополнения — vilka; оригинальный проект и базовый мод — EVV1E.
