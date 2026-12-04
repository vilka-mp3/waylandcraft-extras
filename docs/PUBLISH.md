# Публикация WaylandCraft Extras на GitHub

Практическая инструкция: как аутентифицироваться, создать **приватный** репозиторий `waylandcraft-extras`, залить исходники и оформить релиз с исходниками и собранным jar. Репозиторий уже инициализирован (ветка `main`, коммиты есть), поэтому команды `git init` не нужны.

Все команды выполняются из корня проекта. Замените `<USER>` на ваш GitHub-логин (для этого проекта — `vilka`, если аккаунт называется иначе, подставьте свой). Пути с пробелами и кириллицей берите в кавычки.

```sh
cd "путь/к/waylandcraft-extras"
```

> **Состояние этой машины:** `gh` не установлен, каталог `~/.ssh` пуст, credential helper не настроен, токена GitHub нет. Поэтому push с этой машины (в том числе агентом/Lead) без вашей аутентификации невозможен — шаги 1–3 (ключ или токен) выполняете вы. На саму сборку и на файлы репозитория это не влияет.

## 0. Что понадобится

- `git` (`git --version`);
- аккаунт GitHub;
- JDK 25 для локальной сборки (`java -version` → 25);
- **SSH-ключ** (вариант A) **или** personal access token (вариант B);
- по желанию GitHub CLI (`gh`) — упрощает создание релиза.

Если имя и e-mail ещё не настроены в git:

```sh
git config --global user.name "Ваше Имя"
git config --global user.email "you@example.com"
```

Все коммиты подписаны как `vilka <356572608+vilka-mp3@users.noreply.github.com>` — личный hostname в историю не попадает. Для будущих коммитов достаточно `git config user.email "356572608+vilka-mp3@users.noreply.github.com"` и `git config user.name "vilka"`.

## 1. Вариант A — SSH (рекомендуется)

### 1.1. Что такое SSH

SSH (Secure Shell) — протокол защищённого доступа. Для GitHub он работает так: у вас на компьютере есть **пара ключей** — приватный (`~/.ssh/id_ed25519`, никому не передаётся) и публичный (`~/.ssh/id_ed25519.pub`). Публичный ключ вы добавляете в свой аккаунт GitHub. При подключении Git доказывает GitHub, что владеет приватным ключом, и пароль по сети не передаётся. GitHub узнаёт вас по ключу, а не по логину/паролю.

### 1.2. Сгенерировать ключ

```sh
ssh-keygen -t ed25519 -C "github@example.com"
```

- `-t ed25519` — современный тип ключа;
- `-C "..."` — комментарий-метка, удобно указать e-mail или «work laptop».

Нажмите Enter, чтобы принять путь по умолчанию (`~/.ssh/id_ed25519`). Парольную фразу (passphrase) можно задать — тогда её спросят при использовании ключа; можно оставить пустой.

Загрузите ключ в агент и скопируйте публичную часть:

```sh
eval "$(ssh-agent -s)"
ssh-add ~/.ssh/id_ed25519
cat ~/.ssh/id_ed25519.pub
```

### 1.3. Добавить ключ на GitHub

1. GitHub → аватар → **Settings**.
2. Слева **SSH and GPG keys** → **New SSH key**.
3. Title — любое (например, «CachyOS»), Key type — **Authentication Key**.
4. Вставьте строку из `cat ~/.ssh/id_ed25519.pub` целиком (начинается с `ssh-ed25519 ...`) → **Add SSH key**.

### 1.4. Проверить

```sh
ssh -T git@github.com
```

Ожидаемый ответ:

```
Hi <USER>! You've successfully authenticated, but GitHub does not provide shell access.
```

Если видите `Permission denied (publickey)` — ключ не добавлен или не загружен в агент: `ssh-add ~/.ssh/id_ed25519`, затем повторите проверку.

### 1.5. Remote для push

```sh
git remote add origin git@github.com:<USER>/waylandcraft-extras.git
```

Если remote `origin` уже существует, замените адрес:

```sh
git remote set-url origin git@github.com:<USER>/waylandcraft-extras.git
```

## 2. Вариант B — HTTPS + personal access token

### 2.1. Что такое токен и где его взять

Personal access token (PAT) — временный пароль для Git/API. Обычный пароль GitHub для `git push` больше не подходит.

1. GitHub → аватар → **Settings**.
2. Слева внизу **Developer settings**.
3. **Personal access tokens**:
   - **Fine-grained tokens** → **Generate new token** — рекомендуемый вариант;
   - либо **Tokens (classic)** → **Generate new token (classic)** — проще, но права шире.
4. Fine-grained: **Repository access** → *Only select repositories* → `waylandcraft-extras`; **Permissions** → **Contents: Read and write** (этого достаточно для push и релизов).
5. Classic: отметьте галочку **`repo`** (полный доступ к приватным репозиториям).
6. **Generate token** и сразу скопируйте — токен показывается один раз.

### 2.2. Как использовать токен, не сохраняя его в репозитории

Переключите remote на HTTPS:

```sh
git remote set-url origin https://github.com/<USER>/waylandcraft-extras.git
```

При первом `git push` Git спросит логин и пароль — введите логин GitHub и **токен вместо пароля**.

Чтобы не вводить токен каждый раз, есть помощники (credential helpers):

```sh
# Временно кэшировать в памяти (по умолчанию 15 минут):
git config --global credential.helper cache
# Хранить во встроенном хранилище ОС (если установлен libsecret):
git config --global credential.helper libsecret
```

**Не используйте** `git config --global credential.helper store` (помощник `git-credential-store`), если не готовы, что токен ляжет открытым текстом в `~/.git-credentials`: любой процесс от вашего имени сможет его прочитать. Не используйте `cache` на общей машине дольше 15 минут. Ещё хуже — токен в URL remote (`https://<TOKEN>@github.com/...`) или в файлах репозитория: он попадёт в `git remote -v`, историю shell и резервные копии. При утечке токена сразу отзовите его в **Settings → Developer settings → Personal access tokens**.

## 3. Создать приватный репозиторий и залить исходники

### 3.1. Репозиторий

**Через веб-интерфейс:**

1. GitHub → **New repository**.
2. Repository name: `waylandcraft-extras`.
3. Visibility: **Private** (доступ только у вас; позже можно открыть).
4. **Не** включайте «Add a README file», «Add .gitignore» и «Choose a license» — репозиторий должен быть пустым, иначе первый push упрётся в чужую историю.
5. **Create repository**.

### 3.2. Проверить, что уходит в push

```sh
git status --short
git ls-files | head -50
```

Убедитесь, что:

- `build/`, `dist/`, `.gradle/`, `run/`, `logs/` **не** попали в индекс (они в `.gitignore`);
- `src/main/resources/libwaylandcraft-extras-linux-x86_64.so` **попал** — это поставляемая нативная библиотека, она должна быть в репозитории;
- `gradle/wrapper/gradle-wrapper.jar` **попал** — без него не работает `./gradlew`;
- в diff нет токенов, паролей, личных файлов и лишних jar-файлов.

Быстрая проверка игнорирования и секретов:

```sh
git check-ignore -v build dist .gradle
git ls-files -ci --exclude-standard          # пусто = всё ок
git grep -I -nE '/home/|/Users/|ghp_|github_pat_|BEGIN .*PRIVATE KEY' -- ':!LICENSE' || true
```

### 3.3. Первый push

```sh
git remote add origin git@github.com:<USER>/waylandcraft-extras.git   # SSH
git push -u origin main
```

Или с HTTPS и токеном:

```sh
git remote set-url origin https://github.com/<USER>/waylandcraft-extras.git
git push -u origin main
```

Если `main` в удалённом репозитории не пустой (например, вы всё же создали его с README):

```sh
git pull --rebase origin main
git push -u origin main
```

Проверка:

```sh
git remote -v
git log --oneline -1
git status
```

## 4. Лицензия GPLv3 — что это значит на практике

### 4.1. Что разрешает и что требует

GNU GPL v3 — сильная копилефт-лицензия. Простыми словами:

- **Разрешает:** использовать программу для любых целей, изучать и менять исходники, распространять копии и изменённые версии, в том числе за деньги.
- **Требует:** при распространении (публикация jar, релиз, передача другу) предоставить получателю **исходный код** под той же лицензией GPLv3, сохранить текст `LICENSE` и уведомления об авторстве, а также отметить внесённые изменения.
- **Запрещает:** распространять бинарник без исходников (или письменного предложения их предоставить) и навязывать дополнительные ограничения поверх GPL.

### 4.2. Почему дополнение обязано оставаться GPLv3

WaylandCraft распространяется по GPLv3 (© EVV1E). Дополнение:

- через миксины и access widener **встраивается в классы WaylandCraft** и вызывает их внутренние методы — то есть образует с базовым модом единую производную/комбинированную работу;
- поставляет **нативную библиотеку**, собранную из форка нативного кода WaylandCraft.

Производная работа от GPLv3-кода при распространении должна распространяться под GPLv3. Перелицензировать её в MIT/проприетарную нельзя.

### 4.3. Что должно быть в репозитории и релизе

- `LICENSE` — полный текст GPLv3 (уже есть в корне);
- раздел о лицензии в `README.md` (есть) и уведомление об авторстве базового мода: «WaylandCraft © EVV1E», ссылка на <https://github.com/EVV1E/waylandcraft>;
- пометка, что проект — производная работа и изменён относительно базового мода (например, в описании релиза: «Add-on for WaylandCraft 2.1.0, patched native library»);
- **доступность исходников**: сам репозиторий (даже приватный — вы даёте доступ получателям) и/или архив исходников, приложенный к релизу (раздел 5). Для GitHub Release достаточно приложить `git archive`-архив и держать репозиторий доступным.
- сохранённые copyright-уведомления в файлах, где они были.

GPLv3 не требует кнопки «donate» или ссылки в интерфейсе, но требует уважать авторство. Поэтому в README и `fabric.mod.json` указаны оба автора: vilka (дополнение) и EVV1E (базовый мод).

## 5. Релиз: jar + исходники

Релиз — страница, откуда пользователи скачивают jar. Собирайте локально (CI этого проекта требует API-заглушек, см. раздел 7).

### 5.1. Собрать артефакты

Текущая версия лежит в `gradle.properties` (`version=0.3.0`). В примерах ниже она обозначена как `<version>`; конкретно сейчас это `0.3.0`.

```sh
./gradlew build
ls -lh build/libs/
```

Получатся:

- `build/libs/waylandcraft-extras-<version>.jar` — сам мод;
- `build/libs/waylandcraft-extras-<version>-sources.jar` — исходники для IDE.

Либо одной командой (сборка + архив исходников + контрольные суммы в `dist/`):

```sh
./scripts/release.sh
```

Скрипт читает версию из `gradle.properties`, собирает проект и складывает в `dist/`:

- `waylandcraft-extras-<version>.jar`;
- `waylandcraft-extras-<version>-sources.jar`;
- `waylandcraft-extras-<version>-source.zip` (архив дерева git);
- `SHA256SUMS.txt`.

Каталог `dist/` в `.gitignore` и в репозиторий не попадает.

### 5.2. Архив исходников вручную

```sh
VERSION="$(sed -n 's/^version=//p' gradle.properties | head -n1)"   # сейчас 0.3.0
mkdir -p dist
git archive --format=zip --prefix="waylandcraft-extras-${VERSION}/" \
  -o "dist/waylandcraft-extras-${VERSION}-source.zip" HEAD
```

Архив делается из коммита `HEAD`, поэтому перед релизом закоммитьте все изменения (`git status` должен быть чистым). GitHub также автоматически прикладывает «Source code (zip)» к каждому тегу, но отдельный архив удобнее и явно требуется условиями задачи.

### 5.3. Тег

```sh
VERSION="$(sed -n 's/^version=//p' gradle.properties | head -n1)"
git tag -a "v${VERSION}" -m "WaylandCraft Extras ${VERSION}"
git push origin "v${VERSION}"
```

### 5.4. Создать релиз: веб-интерфейс (gh не установлен)

1. Откройте репозиторий → **Releases** → **Draft a new release**.
2. **Choose a tag** → выберите `v0.3.0` (текущая версия; для другой версии — соответствующий тег) или создайте тег здесь же.
3. Title: `WaylandCraft Extras 0.3.0`.
4. Описание — требования и изменения, например:

   > Add-on for WaylandCraft 2.1.0 (Minecraft 26.1.2, Fabric Loader 0.20.1, Java 25, Linux x86_64/Wayland). Requires `waylandcraft-2.1.0.jar` and Fabric API in `mods/`. Adds sectioned settings with a Russian/English switch and optional Mod Menu support, per-camera window layouts, follow mode, carry mode (X), the third-person editor (M), and fixes the Alt+Q capture-overlay crash.

5. **Attach binaries**: приложите файлы из `dist/`:
   - `waylandcraft-extras-0.3.0.jar`;
   - `waylandcraft-extras-0.3.0-sources.jar`;
   - `waylandcraft-extras-0.3.0-source.zip`.
6. **Publish release**.

### 5.5. Тот же релиз через `gh` (если поставите CLI)

```sh
# Arch/CachyOS:
sudo pacman -S github-cli
gh auth login
```

Точная команда (версия берётся из `gradle.properties`):

```sh
VERSION="$(sed -n 's/^version=//p' gradle.properties | head -n1)"
gh release create "v${VERSION}" \
  "dist/waylandcraft-extras-${VERSION}.jar" \
  "dist/waylandcraft-extras-${VERSION}-sources.jar" \
  "dist/waylandcraft-extras-${VERSION}-source.zip" \
  --title "WaylandCraft Extras ${VERSION}" \
  --notes "Add-on for WaylandCraft 2.1.0 (Minecraft 26.1.2, Fabric Loader 0.20.1, Java 25, Linux x86_64/Wayland). Requires waylandcraft-2.1.0.jar and Fabric API in mods/. Adds sectioned settings with a Russian/English switch and optional Mod Menu support, per-camera layouts, follow mode, carry mode, the third-person editor; fixes the Alt+Q capture-overlay crash."
```

**Не прикладывайте** jar базового мода `waylandcraft-2.1.0.jar` к своему релизу — пользователи берут его с официальной страницы WaylandCraft, а лишняя копия сбивает с толку и усложняет обновления.

Релиз — это и есть основа для загрузки на Modrinth: там понадобятся тот же jar и ссылка на исходники.

## 6. Что не должно попасть в репозиторий (аудит)

Проверено на текущем состоянии:

- в репозитории только исходники, документация, лицензия, Gradle wrapper, `tools/`, `scripts/` и нативная `.so`;
- в истории только исходники и документы проекта, удалённых личных файлов нет;
- в текстовых отслеживаемых файлах нет токенов, ключей, паролей и личных путей: эта инструкция специально использует относительный `путь/к/waylandcraft-extras`, а не `/home/<user>/...`;
- `build/`, `dist/`, `.gradle/`, `*.jar` (кроме wrapper), `*.log`, IDE-файлы и `run/` игнорируются; `.so` намеренно не игнорируется.

**Отдельная находка — нативная библиотека.** В `libwaylandcraft-extras-linux-x86_64.so` остались строки с путями сборки Rust-зависимостей: около 438 вхождений `/home/<user>/.cargo/...` (имена пользователя и домашнего каталога, не секреты). Это не утечка токенов, но лишняя персональная информация; она же попадёт в jar и в архив релиза. Для приватного репозитория это терпимо, но **перед публикацией** (открытием репозитория) пересоберите библиотеку с перезаписью путей:

```sh
# пересборка в форке, пути cargo заменяются на нейтральные
RUSTFLAGS="--remap-path-prefix=/home/<user>=/build" cargo build --release
# и положите новый .so в src/main/resources/
```

Проверить текущее состояние:

```sh
strings -a src/main/resources/libwaylandcraft-extras-linux-x86_64.so | grep -c '/home/'
```

Проверяйте перед каждым push:

```sh
git status --short
git ls-files -ci --exclude-standard
git grep -I -nE '/home/|/Users/|ghp_|github_pat_|BEGIN .*PRIVATE KEY' -- ':!LICENSE' || true
```

Случайно закоммиченный секрет удаляется из истории только перезаписью (`git filter-repo`/BFG) и сменой токена; проще не коммитить.

## 7. CI (необязательно, позже)

Дополнение компилируется не против стокового WaylandCraft 2.1.0, а против форка с расширенными классами API (`../waylandcraft-kill`). В репозитории форка нет, поэтому обычный CI «на каждый push» проект не соберёт. Есть два пути:

- **Рекомендуемый:** собирать локально и прикладывать артефакты к GitHub Release (раздел 5). CI не обязателен.
- **Ручной workflow** `.github/workflows/build.yml`: запускается через **Actions → Build → Run workflow**, скачивает готовый архив API-заглушек из вспомогательного релиза и собирает jar. Для этого нужно один раз опубликовать заглушки:

  ```sh
  # в ../waylandcraft-kill: ./gradlew compileJava
  ./gradlew widenWaylandCraftApi
  jar --create --file waylandcraft-api-stubs-2.1.0.jar -C build/wc-api .
  gh release create api-stubs-2.1.0 waylandcraft-api-stubs-2.1.0.jar \
    --title "WaylandCraft API stubs 2.1.0" \
    --notes "Compile-time API classes for CI. Not a mod." --prerelease
  ```

  Тег по умолчанию — `api-stubs-2.1.0` (поле `stub_release_tag` в workflow). Workflow использует только `GITHUB_TOKEN` с правом `contents: read`; секретов добавлять не нужно. Через веб-интерфейс это тот же релиз с галочкой **Set as a pre-release**.

## 8. Частые проблемы

- **`Permission denied (publickey)`** — ключ не добавлен в GitHub или не загружен в агент: `ssh-add ~/.ssh/id_ed25519`, затем `ssh -T git@github.com`.
- **`Support for password authentication was removed`** — обычный пароль не подойдёт, нужен токен (раздел 2) или SSH (раздел 1).
- **`! [rejected] main -> main (fetch first)`** — удалённый репозиторий не пустой: `git pull --rebase origin main`, затем push; либо пересоздайте пустой репозиторий.
- **GitHub предупреждает о размере файла** — `.so` весит ~19 МБ, это меньше лимита 100 МБ; Git LFS не нужен. Не коммитьте `build/` и `dist/`.
- **`gh: command not found`** — CLI не установлен; используйте веб-интерфейс (5.4) или установите пакет `github-cli` (5.5). На этой машине `gh` действительно нет.
- **`./gradlew: Permission denied`** — `chmod +x gradlew`.
- **CI падает на `widenWaylandCraftApi`** — нет `../waylandcraft-kill/build/classes/java/main`; см. раздел 7.
- **`credential.helper store` и утечка** — токен лежит открытым текстом в `~/.git-credentials`; удалите файл, смените helper на `libsecret`/`cache` и отзовите токен.

## 9. Чек-лист релиза

- [ ] `git status` чистый, все изменения закоммичены;
- [ ] `git ls-files -ci --exclude-standard` пусто;
- [ ] `./gradlew build` проходит (JDK 25, форк WaylandCraft рядом);
- [ ] `./scripts/release.sh` собрал `dist/` (jar + sources + source.zip + SHA256SUMS);
- [ ] создан и отправлен тег `v<version>` (`v0.3.0`);
- [ ] релиз на GitHub содержит оба jar и архив исходников;
- [ ] в описании релиза указаны требования (WaylandCraft 2.1.0, Java 25, Linux x86_64);
- [ ] `LICENSE` и упоминания EVV1E на месте;
- [ ] если репозиторий станет публичным — `.so` пересобрана с `--remap-path-prefix` (раздел 6).
