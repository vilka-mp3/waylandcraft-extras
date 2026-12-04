# Publishing WaylandCraft Extras on GitHub

A practical guide: how to authenticate, create the `waylandcraft-extras` repository, push the sources and publish a release with the sources and the built jar. The repository is already initialised (branch `main`, commits exist), so `git init` is not needed.

All commands are run from the project root. Replace `<USER>` with the GitHub account name (for this project: `vilka-mp3`). Quote paths that contain spaces.

```sh
cd "path/to/waylandcraft-extras"
```

## 0. What you need

- `git` (`git --version`);
- a GitHub account;
- JDK 25 for a local build (`java -version` → 25);
- an **SSH key** (option A) **or** a personal access token (option B);
- optionally the GitHub CLI (`gh`), which simplifies release creation.

If the git identity is not configured yet:

```sh
git config --global user.name "Your Name"
git config --global user.email "you@example.com"
```

The commits in this repository are signed as `vilka <356572608+vilka-mp3@users.noreply.github.com>`, so no personal hostname ends up in the history. For future commits use the same address.

## 1. Option A — SSH

### 1.1. What SSH is

SSH (Secure Shell) is a protocol for secure access. For GitHub it works like this: your machine has a **key pair** — the private key (`~/.ssh/id_ed25519`, never shared) and the public key (`~/.ssh/id_ed25519.pub`). You add the public key to your GitHub account. When Git connects, it proves to GitHub that it owns the private key, and no password is sent over the network.

### 1.2. Generate a key

```sh
ssh-keygen -t ed25519 -C "github@example.com"
```

- `-t ed25519` — a modern key type;
- `-C "..."` — a comment/label (an e-mail or "work laptop" is fine).

Press Enter to accept the default path (`~/.ssh/id_ed25519`). A passphrase is optional; leave it empty if you do not want to type it on every use.

Load the key into the agent and print the public part:

```sh
eval "$(ssh-agent -s)"
ssh-add ~/.ssh/id_ed25519
cat ~/.ssh/id_ed25519.pub
```

### 1.3. Add the key on GitHub

1. GitHub → avatar → **Settings**.
2. On the left: **SSH and GPG keys** → **New SSH key**.
3. Title: anything (e.g. "CachyOS"), Key type: **Authentication Key**.
4. Paste the whole line printed by `cat` (it starts with `ssh-ed25519 ...`) → **Add SSH key**.

### 1.4. Verify

```sh
ssh -T git@github.com
```

Expected answer:

```
Hi <USER>! You've successfully authenticated, but GitHub does not provide shell access.
```

If you get `Permission denied (publickey)`, the key is not added to GitHub or not loaded into the agent: run `ssh-add ~/.ssh/id_ed25519` and check again.

### 1.5. Remote for pushing

```sh
git remote add origin git@github.com:<USER>/waylandcraft-extras.git
```

If `origin` already exists:

```sh
git remote set-url origin git@github.com:<USER>/waylandcraft-extras.git
```

## 2. Option B — HTTPS + personal access token

### 2.1. What a token is and where to get one

A personal access token (PAT) is a temporary password for Git and the API. The regular GitHub password no longer works for `git push`.

1. GitHub → avatar → **Settings**.
2. At the bottom left: **Developer settings**.
3. **Personal access tokens**:
   - **Fine-grained tokens** → **Generate new token** — recommended;
   - or **Tokens (classic)** → **Generate new token (classic)** — simpler but broader permissions.
4. Fine-grained: **Repository access** → *Only select repositories* → `waylandcraft-extras`; **Permissions** → **Contents: Read and write** (enough for pushing and releases).
5. Classic: tick the **`repo`** scope.
6. **Generate token** and copy it immediately — it is shown only once.

> Fine-grained tokens can only touch repositories they were granted access to. A token created before a new repository exists has no access to it: edit the token and add the repository (or use "All repositories").

### 2.2. Using the token without saving it in the repository

Switch the remote to HTTPS:

```sh
git remote set-url origin https://github.com/<USER>/waylandcraft-extras.git
```

On the first `git push` Git asks for a username and a password — enter your GitHub login and the **token as the password**.

To avoid typing it every time, use a credential helper:

```sh
# Cache in memory (15 minutes by default):
git config --global credential.helper cache
# Store in the OS keyring (if libsecret is installed):
git config --global credential.helper libsecret
```

**Do not use** `credential.helper store` (`git-credential-store`) unless you accept that the token is written in plain text to `~/.git-credentials`. Never put the token into the remote URL (`https://<TOKEN>@github.com/...`) or into repository files: it would leak through `git remote -v`, the shell history and backups. If a token leaks, revoke it immediately in **Settings → Developer settings → Personal access tokens**.

## 3. Create the repository and push the sources

### 3.1. Repository

**Using the web UI:**

1. GitHub → **New repository**.
2. Repository name: `waylandcraft-extras`.
3. Visibility: your choice (private or public).
4. Do **not** enable "Add a README file", "Add .gitignore" or "Choose a license" — the repository must be empty, otherwise the first push hits a foreign history.
5. **Create repository**.

Changing visibility later: **Settings → Danger Zone → Change visibility**.

### 3.2. Check what is going to be pushed

```sh
git status --short
git ls-files | head -50
```

Make sure that:

- `build/`, `dist/`, `.gradle/`, `run/`, `logs/` are **not** staged (they are in `.gitignore`);
- `src/main/resources/libwaylandcraft-extras-linux-x86_64.so` **is** staged — it is a shipped native library and must be in the repository;
- `gradle/wrapper/gradle-wrapper.jar` **is** staged — `./gradlew` needs it;
- the diff contains no tokens, passwords, personal files or extra jars.

Quick ignore/secret checks:

```sh
git check-ignore -v build dist .gradle
git ls-files -ci --exclude-standard          # empty = fine
git grep -I -nE '/home/|/Users/|ghp_|github_pat_|BEGIN .*PRIVATE KEY' -- ':!LICENSE' || true
```

### 3.3. First push

```sh
git remote add origin git@github.com:<USER>/waylandcraft-extras.git   # SSH
git push -u origin main
```

Or with HTTPS and a token:

```sh
git remote set-url origin https://github.com/<USER>/waylandcraft-extras.git
git push -u origin main
```

If `main` on the remote is not empty (for example, a README was created during repo creation):

```sh
git pull --rebase origin main
git push -u origin main
```

Verify:

```sh
git remote -v
git log --oneline -1
git status
```

## 4. GPLv3 in practice

### 4.1. What it allows and requires

GNU GPL v3 is a strong copyleft license. In plain words:

- **Allows:** using the program for any purpose, studying and modifying the sources, distributing copies and modified versions, including commercially.
- **Requires:** when distributing (a jar, a release, handing it to a friend), give the recipient the **source code** under the same GPLv3 license, keep the `LICENSE` text and the copyright notices, and mark the changes you made.
- **Forbids:** distributing binaries without the sources (or a written offer to provide them) and adding extra restrictions on top of the GPL.

### 4.2. Why this add-on must stay GPLv3

WaylandCraft is distributed under GPLv3 (© EVV1E). This add-on:

- hooks into **WaylandCraft classes** through mixins and the access widener and calls their internal methods — it forms a single derivative/combined work with the base mod;
- ships a **native library** built from a fork of WaylandCraft's native code.

A derivative work of GPLv3 code must be distributed under GPLv3; it cannot be relicensed as MIT or proprietary.

### 4.3. What must be in the repository and in a release

- `LICENSE` — the full GPLv3 text (already in the repository root);
- a license section in `README.md` (present) and the base-mod notice: "WaylandCraft © EVV1E", a link to <https://github.com/EVV1E/waylandcraft>;
- a note that the project is a derivative work and is modified compared to the base mod (for example in the release description: "Add-on for WaylandCraft 2.1.0, patched native library");
- **availability of the sources**: the repository itself (even a private one — you grant access to recipients) and/or the source archive attached to the release (section 5);
- the copyright notices kept in the files where they were.

## 5. Release: jar + sources

A release is the page users download the jar from. Build locally (the CI of this project needs API stubs, see section 7).

### 5.1. Build the artifacts

The current version lives in `gradle.properties` (`version=0.4.1`). In the examples below it is `<version>`.

```sh
./gradlew build
ls -lh build/libs/
```

You get:

- `build/libs/waylandcraft-extras-<version>.jar` — the mod itself;
- `build/libs/waylandcraft-extras-<version>-sources.jar` — sources for IDE use.

Or in one command (build + source archive + checksums into `dist/`):

```sh
./scripts/release.sh
```

The script reads the version from `gradle.properties`, builds the project and puts into `dist/`:

- `waylandcraft-extras-<version>.jar`;
- `waylandcraft-extras-<version>-sources.jar`;
- `waylandcraft-extras-<version>-source.zip` (a git archive of the tree);
- `SHA256SUMS.txt`.

`dist/` is in `.gitignore` and is not committed.

### 5.2. Source archive by hand

```sh
VERSION="$(sed -n 's/^version=//p' gradle.properties | head -n1)"   # currently 0.4.1
mkdir -p dist
git archive --format=zip --prefix="waylandcraft-extras-${VERSION}/" \
  -o "dist/waylandcraft-extras-${VERSION}-source.zip" HEAD
```

The archive is made from the `HEAD` commit, so commit everything before releasing (`git status` must be clean). GitHub also attaches "Source code (zip)" to every tag automatically, but a separate archive is more convenient and explicit.

### 5.3. Tag

```sh
VERSION="$(sed -n 's/^version=//p' gradle.properties | head -n1)"
git tag -a "v${VERSION}" -m "WaylandCraft Extras ${VERSION}"
git push origin "v${VERSION}"
```

### 5.4. Create the release in the web UI (when `gh` is not installed)

1. Open the repository → **Releases** → **Draft a new release**.
2. **Choose a tag** → `v0.4.1` (or the current version).
3. Title: `WaylandCraft Extras 0.4.1`.
4. Description — requirements and changes, for example:

   > Add-on for WaylandCraft 2.1.0 (Minecraft 26.1.2, Fabric Loader 0.20.1, Java 25, Linux x86_64/Wayland). Requires `waylandcraft-2.1.0.jar` and Fabric API in `mods/`. Adds sectioned settings with a Russian/English switch and optional Mod Menu support, per-camera window layouts, follow mode, carry mode (X), the third-person editor (M), and fixes the Alt+Q capture-overlay crash.

5. **Attach binaries**: the files from `dist/`:
   - `waylandcraft-extras-0.4.1.jar`;
   - `waylandcraft-extras-0.4.1-sources.jar`;
   - `waylandcraft-extras-0.4.1-source.zip`.
6. **Publish release**.

### 5.5. The same release through `gh` (if you install the CLI)

```sh
# Arch/CachyOS:
sudo pacman -S github-cli
gh auth login
```

Exact command (the version comes from `gradle.properties`):

```sh
VERSION="$(sed -n 's/^version=//p' gradle.properties | head -n1)"
gh release create "v${VERSION}" \
  "dist/waylandcraft-extras-${VERSION}.jar" \
  "dist/waylandcraft-extras-${VERSION}-sources.jar" \
  "dist/waylandcraft-extras-${VERSION}-source.zip" \
  --title "WaylandCraft Extras ${VERSION}" \
  --notes "Add-on for WaylandCraft 2.1.0 (Minecraft 26.1.2, Fabric Loader 0.20.1, Java 25, Linux x86_64/Wayland). Requires waylandcraft-2.1.0.jar and Fabric API in mods/."
```

**Do not attach** the base mod's `waylandcraft-2.1.0.jar` to your release — users download it from the official WaylandCraft page, and an extra copy is confusing.

The release is also the basis for a Modrinth upload: the same jar plus a link to the sources.

## 6. What must not end up in the repository (audit)

Checked for the current state:

- the repository contains only sources, documentation, the license, the Gradle wrapper, `tools/`, `scripts/` and the native `.so`;
- the history contains only project sources and documents, with no deleted personal files;
- tracked text files contain no tokens, keys, passwords or personal paths;
- `build/`, `dist/`, `.gradle/`, `*.jar` (except the wrapper), `*.log`, IDE files and `run/` are ignored; the `.so` is deliberately not ignored.

**A separate finding — the native library.** `libwaylandcraft-extras-linux-x86_64.so` still contains Rust build paths: about 438 occurrences of `/home/<user>/.cargo/...` (a user name and home path, not secrets). This is not a token leak, but it is unnecessary personal information, and it also ends up in the jar and the release archive. Before making the repository public, rebuild the library with path remapping:

```sh
# rebuild in the fork, cargo paths are replaced with neutral ones
RUSTFLAGS="--remap-path-prefix=/home/<user>=/build" cargo build --release
# and put the new .so into src/main/resources/
```

Check the current state:

```sh
strings -a src/main/resources/libwaylandcraft-extras-linux-x86_64.so | grep -c '/home/'
```

Check before every push:

```sh
git status --short
git ls-files -ci --exclude-standard
git grep -I -nE '/home/|/Users/|ghp_|github_pat_|BEGIN .*PRIVATE KEY' -- ':!LICENSE' || true
```

A committed secret can only be removed from history by rewriting it (`git filter-repo`/BFG) and rotating the token; it is easier not to commit it.

## 7. CI (optional, later)

The add-on compiles not against stock WaylandCraft 2.1.0 but against a fork with widened API classes (`../waylandcraft-kill`). That fork is not in this repository, so a normal "on every push" CI cannot build the project. Two options:

- **Recommended:** build locally and attach the artifacts to a GitHub Release (section 5). CI is optional.
- **Manual workflow** `.github/workflows/build.yml`: started from **Actions → Build → Run workflow**, downloads a prepared API-stub archive from an auxiliary release and builds the jar. The stubs must be published once:

  ```sh
  # in ../waylandcraft-kill: ./gradlew compileJava
  ./gradlew widenWaylandCraftApi
  jar --create --file waylandcraft-api-stubs-2.1.0.jar -C build/wc-api .
  gh release create api-stubs-2.1.0 waylandcraft-api-stubs-2.1.0.jar \
    --title "WaylandCraft API stubs 2.1.0" \
    --notes "Compile-time API classes for CI. Not a mod." --prerelease
  ```

  The default tag is `api-stubs-2.1.0` (the `stub_release_tag` field in the workflow). The workflow uses only `GITHUB_TOKEN` with `contents: read`; no secrets are needed. In the web UI it is the same release with **Set as a pre-release** ticked.

## 8. Troubleshooting

- **`Permission denied (publickey)`** — the key is not added to GitHub or not loaded into the agent: `ssh-add ~/.ssh/id_ed25519`, then `ssh -T git@github.com`.
- **`Support for password authentication was removed`** — the regular password is not accepted; use a token (section 2) or SSH (section 1).
- **`! [rejected] main -> main (fetch first)`** — the remote repository is not empty: `git pull --rebase origin main`, then push; or create an empty repository again.
- **GitHub warns about file size** — the `.so` is ~19 MB, below the 100 MB limit; Git LFS is not needed. Do not commit `build/` or `dist/`.
- **`gh: command not found`** — the CLI is not installed; use the web UI (5.4) or install the `github-cli` package (5.5).
- **`./gradlew: Permission denied`** — `chmod +x gradlew`.
- **CI fails at `widenWaylandCraftApi`** — there is no `../waylandcraft-kill/build/classes/java/main`; see section 7.
- **`credential.helper store` leaked the token** — delete `~/.git-credentials`, switch the helper to `libsecret`/`cache` and revoke the token.

## 9. Release checklist

- [ ] `git status` is clean, all changes are committed;
- [ ] `git ls-files -ci --exclude-standard` is empty;
- [ ] `./gradlew build` passes (JDK 25, WaylandCraft fork next to the project);
- [ ] `./scripts/release.sh` produced `dist/` (jar + sources + source.zip + SHA256SUMS);
- [ ] the `v<version>` tag is created and pushed (`v0.4.1`);
- [ ] the GitHub release contains both jars and the source archive;
- [ ] the release description lists the requirements (WaylandCraft 2.1.0, Java 25, Linux x86_64);
- [ ] `LICENSE` and the EVV1E credits are in place;
- [ ] if the repository becomes public, the `.so` is rebuilt with `--remap-path-prefix` (section 6).
