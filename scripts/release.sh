#!/usr/bin/env bash
#
# Build WaylandCraft Extras and assemble the release assets in dist/:
#   • waylandcraft-extras-<version>.jar
#   • waylandcraft-extras-<version>-sources.jar
#   • waylandcraft-extras-<version>-source.zip   (git archive of HEAD)
#   • SHA256SUMS.txt
#
# Usage:
#   ./scripts/release.sh                 # clean tracked tree, build, assemble
#   ./scripts/release.sh --allow-dirty    # allow uncommitted tracked changes
#   ./scripts/release.sh -Pwc_fork_dir=/path/to/fork   # extra args → Gradle
#
# The script does NOT tag, push or upload anything: it only prepares files.
# The version is read from gradle.properties.
#
# Requires: JDK 25, the compiled WaylandCraft fork (../waylandcraft-kill by
# default), git, and a git repository with at least one commit.

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/.." && pwd)"
cd -- "${ROOT_DIR}"

NAME="waylandcraft-extras"
ALLOW_DIRTY=0
GRADLE_ARGS=()

for arg in "$@"; do
	if [[ "${arg}" == "--allow-dirty" ]]; then
		ALLOW_DIRTY=1
	else
		GRADLE_ARGS+=("${arg}")
	fi
done

# ── Version from gradle.properties ──────────────────────────────────────────
VERSION="$(sed -n -E 's/^[[:space:]]*version[[:space:]]*=[[:space:]]*([^[:space:]]+).*/\1/p' gradle.properties | head -n 1)"
if [[ -z "${VERSION}" ]]; then
	echo "error: cannot read 'version' from gradle.properties" >&2
	exit 1
fi

JAR="build/libs/${NAME}-${VERSION}.jar"
SOURCES_JAR="build/libs/${NAME}-${VERSION}-sources.jar"
SOURCE_ZIP="dist/${NAME}-${VERSION}-source.zip"

echo "==> Version: ${VERSION}"

# ── Safety checks ───────────────────────────────────────────────────────────
if ! git rev-parse --verify HEAD >/dev/null 2>&1; then
	echo "error: the git repository has no commits; commit first" >&2
	exit 1
fi

if [[ "${ALLOW_DIRTY}" -eq 0 ]] && [[ -n "$(git status --porcelain --untracked-files=no)" ]]; then
	echo "error: tracked files have uncommitted changes; the source zip would not match the jar." >&2
	echo "       Commit the changes, or pass --allow-dirty to build anyway." >&2
	exit 1
fi

if [[ "${ALLOW_DIRTY}" -eq 1 ]]; then
	echo "warning: --allow-dirty given; the source zip is HEAD and may not match the working tree" >&2
fi

if ! command -v java >/dev/null 2>&1; then
	echo "error: 'java' not found; JDK 25 is required" >&2
	exit 1
fi

# ── Build ───────────────────────────────────────────────────────────────────
echo "==> ./gradlew build ${GRADLE_ARGS[*]:-}"
./gradlew build "${GRADLE_ARGS[@]}"

if [[ ! -f "${JAR}" ]]; then
	echo "error: ${JAR} was not produced; check the Gradle output" >&2
	exit 1
fi
if [[ ! -f "${SOURCES_JAR}" ]]; then
	echo "error: ${SOURCES_JAR} was not produced (the 'sourcesJar' task is missing?)" >&2
	exit 1
fi

# ── Assemble dist/ ──────────────────────────────────────────────────────────
mkdir -p dist

cp -f -- "${JAR}" "dist/"
cp -f -- "${SOURCES_JAR}" "dist/"

# Source archive from the exact commit the jar was built from.
echo "==> git archive HEAD → ${SOURCE_ZIP}"
git archive --format=zip --prefix="${NAME}-${VERSION}/" -o "${SOURCE_ZIP}" HEAD

# ── Checksums ───────────────────────────────────────────────────────────────
if command -v sha256sum >/dev/null 2>&1; then
	( cd dist && sha256sum \
		"$(basename "${JAR}")" \
		"$(basename "${SOURCES_JAR}")" \
		"$(basename "${SOURCE_ZIP}")" > SHA256SUMS.txt )
fi

# ── Result ──────────────────────────────────────────────────────────────────
echo
echo "==> Release assets in ${ROOT_DIR}/dist:"
ls -lh dist/
echo
echo "Next: git tag -a v${VERSION} -m \"WaylandCraft Extras ${VERSION}\" && git push origin v${VERSION}"
echo "      then create a GitHub Release and attach the files above (see docs/PUBLISH.md)."
