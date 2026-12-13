#!/usr/bin/env bash
set -eu
set -o pipefail
PKG=com.magdytawfik.sabahmasa
mkdir -p evidence
adb shell wm size 540x1120
adb shell wm density 280
adb shell settings put global window_animation_scale 0
adb shell settings put global show_first_crash_dialog 0
adb shell settings put secure anr_show_background 0
adb shell am force-stop com.google.android.apps.nexuslauncher
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am start -W -n "$PKG/.MainActivity" | tee evidence/startup.txt
adb shell am force-stop "$PKG"
adb shell am instrument -w "$PKG.test/androidx.test.runner.AndroidJUnitRunner" | tee evidence/instrumentation.txt
for shot in 01-home 02-reading 03-complete 04-settings-dark 05-verse-end 06-virtue 07-no-virtue 08-resumed 09-history 10-evening 11-reading-dark; do
  adb exec-out run-as "$PKG" cat "files/$shot.png" > "evidence/$shot.png"
  file "evidence/$shot.png" | grep -q "PNG image" || rm "evidence/$shot.png"
done
adb logcat -d -s AndroidRuntime > evidence/runtime.txt
grep -Eq 'OK \([0-9]+ test' evidence/instrumentation.txt
