# Публикация WaylandCraft Extras на GitHub

Пошаговая инструкция: создать репозиторий, залить исходники, собрать и опубликовать релиз.

Все команды выполняются из корня проекта:

```sh
cd "/home/vilka/Проекты/waylandcraft-extras"
```

Замените `<USER>` на ваш GitHub-логин, `<REPO>` — на имя репозитория (рекомендуется `waylandcraft-extras`). Пути с пробелами и кириллицей берите в кавычки.

## 0. Что понадобится

- `git` (`git --version`);
- аккаунт GitHub;
- JDK 25 для локальной сборки (`java -version` → 25);
- по желанию GitHub CLI (`gh --version`) — упрощает создание репозитория и релизов;
- SSH-ключ **или** personal access token.

Если имя и e-mail ещё не настроены в git:

```sh
git config --global user.name "Ваше Имя"
git config --global user.email "you@example.com"
```

## 1. Создайте пустой репозиторий на GitHub

**Через веб-интерфейс:**

1. GitHub → **New repository**.
2. Repository name: `waylandcraft-extras` (или `<REPO>`).
3. Visibility: **Public** (открытый исходный код) или Private.
4. **Не** включайте «Add a README file», «Add .gitignore» и «Choose a license» — репозиторий должен быть пустым, иначе первый push упрётся в чужую историю.
5. **Create repository**.

**Или через gh:**

```sh
gh repo create <USER>/<REPO> --public \
  --description "WaylandCraft Extras — add-on for WaylandCraft 2.1.0"
```

Команда создаёт пустой репозиторий на GitHub; remote `origin` добавим вручную ниже (без флага `--source` gh не привязывает локальную папку).

## 2. Проверьте, что попадёт в коммит

```sh
git init -b main
git add .
git status --short
```

Убедитесь, что:

- `build/`, `.gradle/`, `run/`, `logs/` **не** попали в индекс;
- `src/main/resources/libwaylandcraft-extras-linux-x86_64.so` **попал** — это поставляемая нативная библиотека, она должна быть в репозитории;
- `gradle/wrapper/gradle-wrapper.jar` **попал** — без него не работает `./gradlew`;
- в diff нет токенов, паролей и лишних jar-файлов.

Быстрая проверка игнорирования:

```sh
git check-ignore -v src/main/resources/libwaylandcraft-extras-linux-x86_64.so \
  || echo "OK: .so не игнорируется"
git ls-files | grep -E '\.so$'
```

## 3. Настройте аутентификацию (один из вариантов)

### Вариант A — SSH (рекомендуется)

```sh
ssh-keygen -t ed25519 -C "github@example.com"   # Enter, Enter, Enter (passphrase — по желанию)
eval "$(ssh-agent -s)"
ssh-add ~/.ssh/id_ed25519
cat ~/.ssh/id_ed25519.pub
```

Скопируйте вывод и добавьте ключ: GitHub → **Settings → SSH and GPG keys → New SSH key**.

Проверка:

```sh
ssh -T git@github.com
# Hi <USER>! You've successfully authenticated, but GitHub does not provide shell access.
```

Remote для SSH:

```sh
git remote add origin git@github.com:<USER>/<REPO>.git
```

### Вариант B — HTTPS + personal access token

1. GitHub → **Settings → Developer settings → Personal access tokens → Fine-grained tokens → Generate new token**.
2. Repository access: только `<USER>/<REPO>`; Permissions → **Contents: Read and write** (нужно для push и релизов).
3. Скопируйте токен — он показывается один раз.
4. Настройте remote:

   ```sh
   git remote add origin https://github.com/<USER>/<REPO>.git
   git config --global credential.helper store
   # Безопаснее, если установлен libsecret:
   # git config --global credential.helper libsecret
   ```

При первом `git push` введите логин и **токен вместо пароля**.

> `credential.helper store` хранит токен в `~/.git-credentials` открытым текстом. Не используйте этот вариант на чужой машине. Токен в URL (`https://<TOKEN>@github.com/...`) и в файлах репозитория — тоже плохая идея; при утечке сразу отзовите токен.

### Вариант C — GitHub CLI

```sh
gh auth login          # GitHub.com → HTTPS → Login with a web browser
gh auth setup-git      # git будет использовать gh как credential helper
```

После этого можно создавать репозитории и релизы прямо из терминала.

## 4. Первый коммит и push

```sh
cd "/home/vilka/Проекты/waylandcraft-extras"
git init -b main            # основная ветка называется main
git add .
git commit -m "WaylandCraft Extras 0.2.0"
git remote add origin git@github.com:<USER>/<REPO>.git   # SSH
# или: git remote add origin https://github.com/<USER>/<REPO>.git
git push -u origin main
```

Одной строкой (SSH, после создания пустого репозитория):

```sh
git init -b main && git add . && git commit -m "WaylandCraft Extras 0.2.0" && git remote add origin git@github.com:<USER>/<REPO>.git && git push -u origin main
```

Если `origin` уже существует:

```sh
git remote set-url origin git@github.com:<USER>/<REPO>.git
git push -u origin main
```

## 5. Проверка

```sh
git remote -v
git log --oneline -1
git status
```

На GitHub должны появиться `README.md`, `LICENSE`, `CONTRIBUTING.md`, `docs/`, `.github/workflows/build.yml` и нативная `.so`.

## 6. GitHub Release с собранным jar

Релиз — это страница с файлами; пользователи скачивают jar оттуда, а не собирают исходники.

1. Соберите jar (см. README, раздел «Сборка из исходников»):

   ```sh
   ./gradlew build
   ls -lh build/libs/
   ```

2. Создайте тег и релиз через `gh`:

   ```sh
   git tag -a v0.2.0 -m "WaylandCraft Extras 0.2.0"
   git push origin v0.2.0
   gh release create v0.2.0 \
     build/libs/waylandcraft-extras-0.2.0.jar \
     build/libs/waylandcraft-extras-0.2.0-sources.jar \
     --title "WaylandCraft Extras 0.2.0" \
     --notes "Add-on for WaylandCraft 2.1.0 (Minecraft 26.1.2, Fabric, Java 25). Requires the base mod waylandcraft-2.1.0.jar in mods/."
   ```

3. Либо через веб: **Releases → Draft a new release → Choose a tag** (создать новый) → прикрепить jar в **Attach binaries** → **Publish release**.

В описании релиза укажите требования, список изменений и ссылку на базовый мод. **Не прикладывайте** jar базового мода — пользователи берут его с официальной страницы WaylandCraft.

## 7. GitHub Actions (позже)

Важно: дополнение компилируется не против стокового WaylandCraft 2.1.0, а против **форка** из `../waylandcraft-kill` (расширенные классы API: состояние следования, раскладки по камерам и т. п.). В репозитории нет ни форка, ни сгенерированных `build/wc-api`, поэтому обычный CI «на каждый push» этот проект не соберёт: стоковый исходник с GitHub не содержит нужных полей и методов.

Есть два пути:

- **Рекомендуемый (release-based):** собирать jar локально и прикладывать к GitHub Release (раздел 6). CI не требуется.
- **Ручной workflow** `.github/workflows/build.yml`: запускается через **Actions → Build → Run workflow** и берёт готовый архив API-заглушек из вспомогательного релиза.

### 7.1. Подготовить API-заглушки (один раз)

Локально, при наличии скомпилированного форка:

```sh
# 1. Классы форка
cd ../waylandcraft-kill
./gradlew compileJava

# 2. Расширенные (public) классы API и архив
cd ../waylandcraft-extras
./gradlew widenWaylandCraftApi
jar --create --file waylandcraft-api-stubs-2.1.0.jar -C build/wc-api .

# 3. Проверить архив
jar --list --file waylandcraft-api-stubs-2.1.0.jar | head
```

Классы попадут в `build/wc-api`; путь к форку можно переопределить: `./gradlew widenWaylandCraftApi -Pwc_fork_dir=/путь/к/форку`. В git этот архив не коммитится (правило проекта: не хранить jar-файлы, кроме нативной `.so`) — он идёт именно в релиз как артефакт.

### 7.2. Опубликовать заглушки как вспомогательный релиз

```sh
gh release create api-stubs-2.1.0 \
  waylandcraft-api-stubs-2.1.0.jar \
  --title "WaylandCraft API stubs 2.1.0" \
  --notes "Compile-time API classes for building WaylandCraft Extras in CI. Not a mod." \
  --prerelease
```

Флаг `--prerelease` не даёт этому релизу стать «Latest». Workflow ищет asset по шаблону `waylandcraft-api-stubs-*.jar` в релизе с тегом `api-stubs-2.1.0`.

Через веб это делается так: **Releases → Draft a new release → Choose a tag** → введите `api-stubs-2.1.0` → прикрепите `waylandcraft-api-stubs-2.1.0.jar` → отметьте **Set as a pre-release** → **Publish release**.

### 7.3. Запустить сборку

1. **Actions** → workflow **Build** → **Run workflow**.
2. Поле `stub_release_tag`: `api-stubs-2.1.0` (значение по умолчанию).
3. Дождитесь успешного завершения и скачайте артефакт `waylandcraft-extras` (внутри `waylandcraft-extras-*.jar` и `-sources.jar`).
4. Приложите jar к обычному релизу (раздел 6) или используйте артефакт как есть.

Workflow использует только `GITHUB_TOKEN` (права `contents: read`); никаких секретов добавлять не нужно. Если вспомогательного релиза нет, шаг скачивания упадёт с ошибкой вида `release not found` — выполните 7.2.

### 7.4. Если позже опубликуете форк

Можно перейти на путь (a): заменить в workflow шаг скачивания заглушек на `git clone` форка в `../waylandcraft-kill`, выполнить там `./gradlew compileJava` и собрать дополнение. Пока форк не опубликован, путь с релизом-заглушкой — самый простой и воспроизводимый.

## 8. Частые проблемы

- **`! [rejected] main -> main (fetch first)`** — репозиторий не пустой (создан с README). Удалите его и создайте заново либо выполните `git pull --rebase origin main` и повторите push.
- **`Permission denied (publickey)`** — ключ не добавлен в GitHub или не загружен в агент: `ssh-add ~/.ssh/id_ed25519`, затем `ssh -T git@github.com`.
- **`Support for password authentication was removed`** — обычный пароль не подойдёт; используйте токен или SSH.
- **GitHub предупреждает о размере файла** — `.so` весит ~19 МБ, это меньше лимита 100 МБ; Git LFS не нужен. Не коммитьте `build/` и `run/`.
- **CI падает на `widenWaylandCraftApi`** — нет `../waylandcraft-kill/build/classes/java/main`. Workflow должен скачать заглушки (7.2) либо путь к форку указан неверно.
- **`./gradlew: Permission denied`** — выполните `chmod +x gradlew`.

## 9. Лицензия при публикации

Код открыт под **GPLv3**. Публикуя репозиторий и релизы:

- сохраняйте `LICENSE` и уведомления об авторстве (WaylandCraft © EVV1E);
- публикуйте полный исходный код — этого требует GPL;
- отмечайте изменения относительно базового мода;
- не удаляйте ссылки на авторов базового мода.
