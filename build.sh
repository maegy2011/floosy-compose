#!/usr/bin/env bash
# Build Flousi (floosy-compose) on the server (workspace-guest / amr).
# Usage: ./build.sh [assembleDebug|assembleRelease|test]
set -euo pipefail

cd "$(dirname "$0")"

export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/temurin-21-jdk-amd64}"

# Low-memory profile for the constrained host (exec budget ~978 MiB).
export GRADLE_OPTS="-Xmx512m -XX:CompressedClassSpaceSize=128m -Dfile.encoding=UTF-8"
export _JAVA_OPTIONS="-Xmx512m"

TASK="${1:-assembleDebug}"
echo "==> ANDROID_HOME=$ANDROID_HOME"
echo "==> JAVA_HOME=$JAVA_HOME"
echo "==> Task: $TASK"

./gradlew "$TASK" --offline --no-daemon --max-workers=1

echo "==> Done. APK output:"
find app/build/outputs -name "*.apk" 2>/dev/null || true
