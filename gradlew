#!/usr/bin/env sh
set -eu
DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST_URL="https://services.gradle.org/distributions/gradle-8.7-bin.zip"
ZIP_PATH="$DIR/gradle-8.7-bin.zip"
UNPACK_DIR="$GRADLE_HOME/wrapper/dists/gradle-8.7-bin"

if [ ! -x "$UNPACK_DIR/gradle-8.7/bin/gradle" ]; then
  mkdir -p "$UNPACK_DIR"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DIST_URL" -o "$ZIP_PATH"
  else
    wget -q "$DIST_URL" -O "$ZIP_PATH"
  fi
  unzip -qo "$ZIP_PATH" -d "$UNPACK_DIR"
  rm -f "$ZIP_PATH"
  chmod +x "$UNPACK_DIR/gradle-8.7/bin/gradle"
fi

exec "$UNPACK_DIR/gradle-8.7/bin/gradle" "$@"
