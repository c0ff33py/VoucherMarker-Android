#!/usr/bin/env bash
# Lightweight Gradle launcher for this project. Downloads the pinned Gradle
# distribution on first use if a matching installation is not available.
set -euo pipefail
GRADLE_VERSION="8.9"
if command -v gradle >/dev/null 2>&1; then
  if gradle --version 2>/dev/null | grep -q "Gradle ${GRADLE_VERSION}"; then
    exec gradle "$@"
  fi
fi
CACHE_ROOT="${GRADLE_USER_HOME:-$HOME/.gradle}/voucher-maker-gradle"
DIST_DIR="${CACHE_ROOT}/gradle-${GRADLE_VERSION}"
if [[ ! -x "${DIST_DIR}/bin/gradle" ]]; then
  mkdir -p "$CACHE_ROOT"
  ZIP="${CACHE_ROOT}/gradle-${GRADLE_VERSION}-bin.zip"
  echo "Gradle ${GRADLE_VERSION} မရှိသေးပါ။ Download လုပ်နေပါတယ်..."
  if ! command -v curl >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then
    echo "curl နဲ့ unzip ကို install လုပ်ပြီး ပြန် run ပါ။" >&2
    exit 1
  fi
  curl -fL --retry 2 "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "$ZIP"
  unzip -q -o "$ZIP" -d "$CACHE_ROOT"
fi
exec "${DIST_DIR}/bin/gradle" "$@"
