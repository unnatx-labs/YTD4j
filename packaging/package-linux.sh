#!/usr/bin/env bash
set -euo pipefail

# Builds self-contained Linux distributions of YTD4j (.deb + portable .tar.gz) using jlink + jpackage.
# Usage: ./packaging/package-linux.sh [--type deb|portable|all] [--version 0.1.0] [--skip-build]

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${REPO_ROOT}"

TYPE="all"
VERSION=""
SKIP_BUILD=false

while [[ $# -gt 0 ]]; do
  case "$1" in
    --type)
      TYPE="$2"
      shift 2
      ;;
    --version)
      VERSION="$2"
      shift 2
      ;;
    --skip-build)
      SKIP_BUILD=true
      shift
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
  esac
done

if [[ -z "${VERSION}" ]]; then
  VERSION="$(mvn --batch-mode --no-transfer-progress -q -DforceStdout help:evaluate -Dexpression=project.version)"
fi

APP_VERSION="${VERSION%%-*}"
if [[ ! "${APP_VERSION}" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "Invalid numeric version derived from '${VERSION}': '${APP_VERSION}'" >&2
  exit 1
fi

ARCH="$(uname -m)"
case "${ARCH}" in
  x86_64|amd64)  ARCH_LABEL="x64" ;;
  aarch64|arm64) ARCH_LABEL="arm64" ;;
  *)             ARCH_LABEL="${ARCH}" ;;
esac

if [[ "${SKIP_BUILD}" == "false" ]]; then
  echo "==> Building and staging JARs with Maven (-Pdist)..."
  mvn --batch-mode --no-transfer-progress -Pdist -DskipTests package
fi

INPUT_DIR="${REPO_ROOT}/target/jpackage-input"
MAIN_JAR="$(basename "$(ls "${INPUT_DIR}"/ytd4j-*.jar | head -n 1)")"
MODULES="$(tr -d '[:space:]' < "${SCRIPT_DIR}/jlink-modules.txt")"
RUNTIME_DIR="${REPO_ROOT}/target/runtime-image"
DIST_DIR="${REPO_ROOT}/target/dist"
APP_STAGE="${DIST_DIR}/app-stage"
DEB_STAGE="${DIST_DIR}/deb-stage"
ICON_PATH="${SCRIPT_DIR}/icons/ytd4j.png"

rm -rf "${RUNTIME_DIR}" "${APP_STAGE}" "${DEB_STAGE}"
mkdir -p "${DIST_DIR}"

echo "==> Building trimmed Java runtime with jlink..."
jlink \
  --add-modules "${MODULES}" \
  --strip-debug \
  --no-man-pages \
  --no-header-files \
  --compress=zip-6 \
  --output "${RUNTIME_DIR}"

COMMON_ARGS=(
  --name "YTD4j"
  --app-version "${APP_VERSION}"
  --vendor "unnatx-labs"
  --copyright "Copyright (c) unnatx-labs"
  --description "Cross-platform YouTube video and playlist downloader wrapping yt-dlp and ffmpeg"
  --input "${INPUT_DIR}"
  --main-jar "${MAIN_JAR}"
  --main-class "com.unnatxlabs.ytd4j.Ytd4jApplication"
  --runtime-image "${RUNTIME_DIR}"
  --icon "${ICON_PATH}"
  --java-options "-XX:+UseG1GC"
)

if [[ "${TYPE}" == "portable" || "${TYPE}" == "all" ]]; then
  echo "==> Building Linux portable app-image..."
  mkdir -p "${APP_STAGE}"
  jpackage --type app-image --dest "${APP_STAGE}" "${COMMON_ARGS[@]}"
  FINAL_TAR="${DIST_DIR}/YTD4j-${VERSION}-linux-${ARCH_LABEL}-portable.tar.gz"
  tar -czf "${FINAL_TAR}" -C "${APP_STAGE}" "YTD4j"
  echo "==> Created Linux portable archive: ${FINAL_TAR}"
fi

if [[ "${TYPE}" == "deb" || "${TYPE}" == "all" ]]; then
  echo "==> Building Linux .deb package..."
  mkdir -p "${DEB_STAGE}"
  jpackage \
    --type deb \
    --dest "${DEB_STAGE}" \
    "${COMMON_ARGS[@]}" \
    --license-file "${REPO_ROOT}/LICENSE" \
    --linux-package-name "ytd4j" \
    --linux-app-category "AudioVideo" \
    --linux-menu-group "AudioVideo;Network;" \
    --linux-shortcut

  BUILT_DEB="$(ls "${DEB_STAGE}"/*.deb | head -n 1)"
  FINAL_DEB="${DIST_DIR}/YTD4j-${VERSION}-linux-${ARCH_LABEL}.deb"
  mv -f "${BUILT_DEB}" "${FINAL_DEB}"
  rm -rf "${DEB_STAGE}"
  echo "==> Created Linux DEB package: ${FINAL_DEB}"
fi

echo "==> Linux packaging complete!"
