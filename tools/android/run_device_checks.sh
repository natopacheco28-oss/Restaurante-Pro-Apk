#!/usr/bin/env bash
set -euo pipefail
: "${BASELINE_ANDROID:?Falta la referencia histórica}"
# Both APKs below are rebuilt here with the same ephemeral TEST key. This does
# not recover the signing key of a previously distributed binary.
(cd android && ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest --stacktrace)
(cd "$BASELINE_ANDROID" && ./gradlew :app:assembleDebug --stacktrace)
python tools/android/verify_in_place_update.py \
  --baseline "$BASELINE_ANDROID/app/build/outputs/apk/debug/app-debug.apk" \
  --current android/app/build/outputs/apk/debug/app-debug.apk \
  --test-apk android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk \
  --report android/app/build/reports/update/update-result.json
(cd android && ./gradlew :app:connectedDebugAndroidTest --stacktrace)
