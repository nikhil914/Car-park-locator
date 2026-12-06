#!/usr/bin/env bash
# Runs inside the emulator step of .github/workflows/store-screenshots.yml.
# Installs the debug app + test APKs, fakes a clean status bar and a GPS position ~70 m from the
# seeded car, runs StoreScreenshotsTest, and pulls the PNGs into ./out/store-screenshots/.
set -euo pipefail
PKG=com.realworldmagic.parkpin

adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

# Clean status bar (System UI demo mode).
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" > /dev/null; }
demo enter
demo clock -e hhmm 0941
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4 -e mobile show -e level 4 -e datatype none
demo notifications -e visible false

# GPS fix near the seeded car (emulator console: longitude first).
( while true; do adb emu geo fix -0.12820 51.50830 25 > /dev/null 2>&1 || true; sleep 1; done ) &
GEO=$!
trap 'kill $GEO 2>/dev/null || true' EXIT
sleep 5

adb shell am instrument -w -e storeScreenshots true \
  -e class "$PKG.StoreScreenshotsTest" \
  "$PKG.test/androidx.test.runner.AndroidJUnitRunner" | tee instrument.log
grep -q "OK (1 test)" instrument.log

mkdir -p out
adb pull "/sdcard/Android/data/$PKG/files/store-screenshots" out/
ls -la out/store-screenshots
