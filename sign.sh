#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
version=$(cat VERSION)
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/35.0.0"
dir="${PKTASK_KEY_DIR:-$HOME/.android/pktask-release}"
test -s "$dir/pktask.p12" && test -s "$dir/password" || { echo "Missing PkTask signing credentials" >&2; exit 1; }
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
mkdir -p build/release
apk="build/release/PkTask-$version.apk"
"$tools/apksigner" sign --ks "$dir/pktask.p12" --ks-key-alias pktask --ks-pass "file:$dir/password" --v4-signing-enabled false --out "$apk" app/build/outputs/apk/release/app-release-unsigned.apk
"$tools/zipalign" -c -P 16 4 "$apk"
"$tools/apksigner" verify --print-certs "$apk"
"$tools/aapt" dump badging "$apk" | grep "^package: name='com.pixelkarma.pktask' .*versionName='$version'"
