# WaylandCraft Extras

Дополнение (add-on) к моду **[WaylandCraft](https://github.com/EVV1E/waylandcraft)** — Wayland-композитору, который работает прямо внутри Minecraft. Дополнение расширяет работу с окнами: раскладки под разные виды камеры, режим следования, перетаскивание окон от третьего лица, улучшенный менеджер окон, лаунчер приложений с избранным и недавними, мост системного буфера обмена и изоляция профиля приложений.

| | |
| --- | --- |
| **Mod ID** | `waylandcraft_extras` |
| **Версия** | 0.2.0 |
| **Minecraft** | 26.1.2 (Fabric) |
| **Базовый мод** | WaylandCraft 2.1.0 |
| **Авторы** | vilka, EVV1E |
| **Лицензия** | GNU GPL v3 — см. [LICENSE](LICENSE) |

> Это клиентское дополнение, а не замена базовому моду. Для работы нужны **оба** jar-файла: `waylandcraft-2.1.0.jar` и `waylandcraft-extras-0.2.0.jar` (плюс Fabric API).

## Что добавляет

### Раскладка окон под каждый вид камеры

Положение и размер каждого окна сохраняются отдельно для трёх профилей:

1. от первого лица;
2. вид спереди — third-person front (иногда его называют «2-м лицом»);
3. от третьего лица (вид сзади).

При переключении вида камеры окна возвращаются на сохранённые места. Старая общая раскладка автоматически переносится в новые профили при первом сохранении окна.

### Режим следования (follow)

Наведитесь на окно и нажмите **R** — окно начнёт плавно следовать за игроком. Повторное **R** по окну выключает следование, **R** без наведения снимает все окна. В настройках мода задаются сторона следования (`right` / `left` / `behind`), дистанция, масштаб для третьего лица и вида спереди, увод окна к краю экрана и параметры сетки следования. Перетаскивание временно замораживает следование; после отпускания окно закрепляется на новом месте.

### Перетаскивание окон от третьего лица

Клавиша **M** открывает режим перемещения: мир остаётся видимым, окна можно таскать мышью и менять их размер. Позиция каждого окна запоминается для текущего профиля камеры. В первом лице режим не открывается. Колесо мыши меняет размер окна, **Ctrl + колесо** — дистанцию (в режиме следования — ручное смещение).

### Улучшения менеджера окон (**B**)

Кнопка **Kill** завершает приложение выбранного окна, **Face** заставляет окно поворачиваться к игроку, **Help** показывает справку. Поддерживается захват клавиатуры (**ALT+Q**) без закрытия экрана, скрытие и закрепление окон, выдача окна предметом.

### Лаунчер приложений (**V**)

Режимы **Все / Недавние / Избранные**, звёздочка для добавления приложения в избранное, список недавно запущенных, поиск и категории.

### Мост буфера обмена

Системный буфер обмена хоста (текст, изображения, файлы) транслируется во внутренний композитор. Скопированное на рабочем столе — например, скриншот — можно вставить внутри окна приложения через **Ctrl+V**.

### Изоляция профиля приложений

Приложения запускаются в отдельном профиле/окружении. Поэтому Discord, Firefox и другие программы открываются внутри игры, даже если их десктопные экземпляры уже запущены.

## Требования

- Linux **x86_64** (AMD64) и активная Wayland-сессия.
- Minecraft **26.1.2** с Fabric Loader **>= 0.19.2** (в сборке используется 0.20.1).
- **Fabric API** (в сборке — `0.155.3+26.1.2`).
- Базовый мод **WaylandCraft 2.1.0**.
- **Java 25**.
- Системные зависимости базового мода: `xkbcommon` (>= 1.11.0), `xkbcommon-tools` (`xkbcli`), для X11-приложений — `xwayland-satellite`. Подробности — в README базового мода.

> Нативная библиотека дополнения собрана только под Linux x86_64. На других архитектурах дополнение загрузится, но откатится к нативной библиотеке базового мода; часть функций, требующих нативных изменений, будет недоступна.

## Установка

1. Установите Fabric Loader для Minecraft 26.1.2 и Fabric API.
2. Скачайте базовый мод WaylandCraft **2.1.0** (с официальной страницы проекта).
3. Положите в папку `mods/`:
   - `waylandcraft-2.1.0.jar` — базовый мод;
   - `waylandcraft-extras-0.2.0.jar` — это дополнение;
   - `fabric-api-...jar`.
4. Запустите игру с Java 25.

Отдельно нативную библиотеку устанавливать не нужно: она уже лежит внутри jar (`libwaylandcraft-extras-linux-x86_64.so`) и подменяет библиотеку базового мода при загрузке.

## Клавиши по умолчанию

| Клавиша | Действие |
| --- | --- |
| **B** | менеджер окон |
| **V** | лаунчер приложений |
| **G** | захват клавиатуры |
| **ALT+Q** | «жёсткий» захват (ESC уходит в окно) |
| **X** (удерживать) | взять / перетащить окно |
| **R** | включить / выключить следование |
| **M** | перемещение окон от третьего лица |

Все клавиши переназначаются в «Настройки → Управление → Waylandcraft».

## Сборка из исходников

Нужны **JDK 25** и исходники форка базового мода рядом с проектом. Gradle wrapper лежит в репозитории (`gradle/wrapper/gradle-wrapper.jar`), поэтому достаточно `./gradlew`.

```sh
# 1. Скомпилировать форк базового мода (нужны только его class-файлы)
cd ../waylandcraft-kill
./gradlew compileJava

# 2. Собрать дополнение
cd ../waylandcraft-extras
./gradlew build
```

Результат: `build/libs/waylandcraft-extras-0.2.0.jar` и `build/libs/waylandcraft-extras-0.2.0-sources.jar`.

Почему нужен именно форк: дополнение обращается к внутренним полям и методам WaylandCraft. Задача `widenWaylandCraftApi` вызывает `tools/widen_classes.py`, который делает классы базового мода публичными и складывает их в `build/wc-api`. Эти классы подключаются только на этапе компиляции (`compileOnly`) и не попадают в итоговый jar. Путь к форку по умолчанию — `../waylandcraft-kill`; его можно переопределить через `-Pwc_fork_dir=/путь/к/форку`.

Нативная библиотека собирается из Rust-исходников форка (`native/`, `cargo build`) и кладётся в `src/main/resources/libwaylandcraft-extras-linux-x86_64.so`. **Этот файл намеренно хранится в git**: это готовый артефакт, он упаковывается в jar и позволяет собирать дополнение без Rust. Пересобирайте его только при изменении нативного кода в форке.

## Публикация на GitHub

Кратко: создайте **пустой** репозиторий (без README и лицензии), выполните первый push, затем приложите собранный jar к GitHub Release. Полная пошаговая инструкция с командами для SSH/HTTPS, релизов и GitHub Actions — в **[docs/PUBLISH.md](docs/PUBLISH.md)**.

```sh
git init -b main
git add .
git commit -m "WaylandCraft Extras 0.2.0"
git remote add origin git@github.com:<USER>/<REPO>.git
git push -u origin main
```

## Лицензия

Проект распространяется по **GNU GPL v3** (полный текст — [LICENSE](LICENSE)), как и базовый WaylandCraft (© EVV1E). Дополнение является производной работой: при распространении сохраняйте лицензию, уведомления об авторстве и предоставляйте исходный код. Авторы дополнения — vilka, EVV1E.

---

## English summary

**WaylandCraft Extras** is an add-on for [WaylandCraft](https://github.com/EVV1E/waylandcraft), a Wayland compositor running inside Minecraft. It adds:

- per-camera window layouts (first person, third-person front, third-person back);
- a follow mode with configurable side, distance and scale;
- a third-person window drag editor;
- window-manager improvements (kill / face / help buttons, capture mode);
- an app launcher with all / recent / favorites modes;
- a host clipboard bridge for text, images and files;
- app launcher profile isolation, so Discord, Firefox and similar apps open inside the game.

Requirements: Linux x86_64 with a Wayland session, Minecraft 26.1.2, Fabric Loader ≥ 0.19.2, Fabric API, the WaylandCraft 2.1.0 base mod, and Java 25. Install by putting the base mod jar and `waylandcraft-extras-x.y.z.jar` into `mods/`. Build with `./gradlew build` (JDK 25) with the WaylandCraft fork sources at `../waylandcraft-kill`; the native library is built from that fork and committed as a shipped artifact. Licensed under GPLv3. See [docs/PUBLISH.md](docs/PUBLISH.md) for publishing to GitHub.
