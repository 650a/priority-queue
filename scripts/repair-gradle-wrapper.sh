#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

GRADLE_VER="${GRADLE_VER:-8.12.1}"
WRAPPER_JAR="gradle/wrapper/gradle-wrapper.jar"

# Normalize line endings + perms if gradlew exists
if [[ -f "./gradlew" ]]; then
  sed -i 's/\r$//' ./gradlew || true
  chmod +x ./gradlew || true
fi

# Quick check: if wrapper works, stop here
if [[ -x "./gradlew" ]] && ./gradlew --version >/dev/null 2>&1; then
  echo "Gradle wrapper OK"
  exit 0
fi

echo "Gradle wrapper missing/broken; regenerating with Gradle ${GRADLE_VER}..."

rm -f gradlew gradlew.bat || true
rm -rf gradle/wrapper || true
mkdir -p gradle/wrapper

TMP_DIR="$(mktemp -d)"
cleanup() { rm -rf "$TMP_DIR"; }
trap cleanup EXIT

curl -L -o "$TMP_DIR/gradle.zip" "https://services.gradle.org/distributions/gradle-${GRADLE_VER}-bin.zip"
unzip -q "$TMP_DIR/gradle.zip" -d "$TMP_DIR"

"$TMP_DIR/gradle-${GRADLE_VER}/bin/gradle" wrapper

sed -i 's/\r$//' ./gradlew || true
chmod +x ./gradlew

./gradlew --version
