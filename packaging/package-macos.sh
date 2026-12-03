#!/usr/bin/env bash
set -euo pipefail

# Builds a self-contained macOS .dmg installer of YTD4j using jlink + jpackage.
# Usage: ./packaging/package-macos.sh [--version 0.1.0] [--skip-build]

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${REPO_ROOT}"

VERSION=""
SKIP_BUILD=false

while [[ $# -gt 0 ]]; do
  case "$1" in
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

# JDK 21 jpackage on macOS rejects major version 0 (JDK-8380634, fixed in JDK 27).
# Use 1.0.0 during jpackage validation and patch CFBundleShortVersionString back to APP_VERSION.
JPACKAGE_MAC_VERSION="${APP_VERSION}"
PATCH_PLIST=false
if [[ "${APP_VERSION}" == 0.* ]]; then
  JPACKAGE_MAC_VERSION="1.0.0"
  PATCH_PLIST=true
fi

ARCH="$(uname -m)"
case "${ARCH}" in
  arm64|aarch64) ARCH_LABEL="arm64" ;;
  x86_64)        ARCH_LABEL="x64" ;;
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
DMG_STAGE="${DIST_DIR}/dmg-stage"
ICON_PATH="${SCRIPT_DIR}/icons/ytd4j.icns"

rm -rf "${RUNTIME_DIR}" "${APP_STAGE}" "${DMG_STAGE}"
mkdir -p "${DIST_DIR}" "${APP_STAGE}" "${DMG_STAGE}"

echo "==> Building trimmed Java runtime with jlink..."
jlink \
  --add-modules "${MODULES}" \
  --strip-debug \
  --no-man-pages \
  --no-header-files \
  --compress=zip-6 \
  --output "${RUNTIME_DIR}"

echo "==> Building macOS .app bundle..."
jpackage \
  --type app-image \
  --dest "${APP_STAGE}" \
  --name "YTD4j" \
  --app-version "${JPACKAGE_MAC_VERSION}" \
  --vendor "unnatx-labs" \
  --copyright "Copyright (c) unnatx-labs" \
  --description "Cross-platform YouTube video and playlist downloader wrapping yt-dlp and ffmpeg" \
  --input "${INPUT_DIR}" \
  --main-jar "${MAIN_JAR}" \
  --main-class "com.unnatxlabs.ytd4j.Ytd4jApplication" \
  --runtime-image "${RUNTIME_DIR}" \
  --icon "${ICON_PATH}" \
  --mac-package-identifier "com.unnatxlabs.ytd4j" \
  --mac-package-name "YTD4j" \
  --java-options "-XX:+UseG1GC" \
  --java-options "-Dapple.awt.application.name=YTD4j" \
  --java-options "-Dapple.awt.application.appearance=system" \
  --java-options "-Dapple.laf.useScreenMenuBar=true"

if [[ "${PATCH_PLIST}" == "true" ]]; then
  PLIST="${APP_STAGE}/YTD4j.app/Contents/Info.plist"
  echo "==> Patching CFBundleShortVersionString to ${APP_VERSION} in Info.plist..."
  /usr/libexec/PlistBuddy -c "Set :CFBundleShortVersionString ${APP_VERSION}" "${PLIST}"
fi

echo "==> Creating macOS DMG installer..."
jpackage \
  --type dmg \
  --dest "${DMG_STAGE}" \
  --name "YTD4j" \
  --app-version "${JPACKAGE_MAC_VERSION}" \
  --vendor "unnatx-labs" \
  --app-image "${APP_STAGE}/YTD4j.app" \
  --icon "${ICON_PATH}" \
  --license-file "${REPO_ROOT}/LICENSE"

BUILT_DMG="$(ls "${DMG_STAGE}"/*.dmg | head -n 1)"
FINAL_DMG="${DIST_DIR}/YTD4j-${VERSION}-macos-${ARCH_LABEL}.dmg"
mv -f "${BUILT_DMG}" "${FINAL_DMG}"
rm -rf "${DMG_STAGE}"

echo "==> Created macOS DMG: ${FINAL_DMG}"
