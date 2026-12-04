# Contributing to WaylandCraft Extras

Thanks for your interest in the project! The add-on is distributed under the **GNU GPL v3**, and any accepted change falls under the same license.

- Repository: https://github.com/vilka-mp3/waylandcraft-extras
- Bugs and ideas: https://github.com/vilka-mp3/waylandcraft-extras/issues
- Original WaylandCraft: https://github.com/EVV1E/waylandcraft

## Before you start

- Check whether an issue or pull request for your topic is already open.
- For larger changes, open an issue first and describe the idea, so the design is agreed before you write code.
- The add-on targets **WaylandCraft 2.1.0** and its mixins. If you update the targeted base-mod version, send a separate PR explaining what changed in the API.

## Fork, branch, build

1. Fork the repository on GitHub.
2. Clone your fork and create a branch:

   ```sh
   git clone git@github.com:<USER>/waylandcraft-extras.git
   cd waylandcraft-extras
   git checkout -b feature/my-change
   ```

3. Building needs **JDK 25** and the sources of the WaylandCraft fork next to the project:

   ```sh
   cd ../waylandcraft-kill
   ./gradlew compileJava

   cd ../waylandcraft-extras
   ./gradlew build
   ```

   The jar ends up in `build/libs/waylandcraft-extras-0.4.2.jar`. If the fork lives elsewhere, pass the path: `./gradlew build -Pwc_fork_dir=/path/to/fork`.

4. Follow the existing code style (tabs, indentation, meaningful comments). Do not reformat files you are not changing — such diffs are hard to review.

## Testing in game

A successful compile is not enough — verify the change in game:

1. Build the jar and put it into the `mods/` folder of a clean Fabric 26.1.2 profile:
   - `waylandcraft-2.1.0.jar` (base mod);
   - `waylandcraft-extras-0.4.2.jar`;
   - Fabric API.
2. Launch the game with Java 25 on Linux x86_64 with a Wayland session.
3. Check the affected features and their combinations: layouts when switching the camera view, follow mode (**R**), dragging (**M**), window manager (**B**), app launcher (**V**), clipboard.
4. Add a short test description to the PR: what was tested, which applications/scenarios, the base-mod version and the OS.
5. If something fails in game, attach `logs/latest.log` (or the relevant crash report) and reproduction steps.

## Pull request rules

- **One PR — one logical change.** Do not mix refactoring, new features and fixes.
- **Do not commit jar files or build artifacts.** The native library `src/main/resources/libwaylandcraft-extras-linux-x86_64.so` is a deliberately shipped artifact and must stay in the repository. `build/`, `.gradle/`, `run/`, `build/wc-api/` are not committed.
- **Do not commit tokens, keys or passwords.** Check `git status` and the diff before pushing.
- **Respect GPLv3:** do not add code under an incompatible license, keep the WaylandCraft copyright notices (© EVV1E) and the notices of this project.
- **Mixins** must stay compatible with WaylandCraft 2.1.0. In the PR, list the base-mod classes/methods you touch and how compatibility was verified.
- **Localisation:** add new interface strings both to `assets/waylandcraft/lang/en_us.json` and `ru_ru.json`.
- **Documentation:** if behaviour, keybinds or requirements change, update `README.md` and, when needed, `docs/`.
- **Build before pushing** (`./gradlew build`) and make sure there are no new compilation warnings or errors.
- Use meaningful commit messages (for example `Fix follow freeze while dragging`), not just “fix”, “update” or “wip”.

## Checklist before a PR

- [ ] The branch is created from the current `main` and contains one logical change.
- [ ] `./gradlew build` passes without new compilation errors.
- [ ] The change was verified in game on Linux + Wayland, and the PR describes the test.
- [ ] New interface strings are added to both `en_us.json` and `ru_ru.json`.
- [ ] `git status`/diff contains no jar files, secrets, tokens or foreign files.
- [ ] The WaylandCraft credits (© EVV1E) and the GPLv3 license are preserved.

## Reporting bugs

In the issue please include:

- the add-on and base-mod versions;
- the Minecraft, Fabric Loader, Fabric API and Java versions;
- the Linux distribution and the Wayland compositor (GNOME/KDE/Hyprland/…);
- reproduction steps and the expected behaviour;
- `logs/latest.log` and, if available, the crash report.
