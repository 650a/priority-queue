#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

./scripts/repair-gradle-wrapper.sh
./gradlew test build --no-daemon
