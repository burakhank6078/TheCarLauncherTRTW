#!/bin/bash
# Runs on the CI emulator (see .github/workflows/emulator-test.yml): $1 = work folder with old.apk, new.apk, app-debug.apk, test.apk
# $2 = the part to run: update (install over the old version, then random touches), drive or media (see EmuTest)
W=$1; PART=$2; O=$W/out; mkdir -p $O; P=com.thecarlauncher
adb shell settings put system accelerometer_rotation 0
adb shell settings put global window_animation_scale 1
note() { echo "$*" | tee -a $O/summary.txt; }
crashes() { adb logcat -d -b crash > $O/crash-$1.txt; adb logcat -d > $O/log-$1.txt; note "$1: $(grep -c 'FATAL EXCEPTION' $O/crash-$1.txt) crashes, $(grep -c 'ANR in com.thecarlauncher' $O/log-$1.txt) hangs"; adb logcat -c; adb logcat -b crash -c; }

if [ $PART = update ]; then
# 1. The published APKs: old version, then the new one over it.
note "old install: $(adb install -g $W/old.apk 2>&1 | tail -1)"
adb shell am start -W -n $P/.LauncherActivity > /dev/null; sleep 8; adb exec-out screencap -p > $O/00-old.png
note "update: $(adb install -r -g $W/new.apk 2>&1 | tail -1)"
adb logcat -c
adb shell am start -W -n $P/.LauncherActivity | tee -a $O/summary.txt; sleep 10; adb exec-out screencap -p > $O/00-new.png
note "version: $(adb shell dumpsys package $P | grep -m1 versionName)"
crashes update
adb uninstall $P > /dev/null
fi

# 2. The test build with the pretend unit inside.
note "test install: $(adb install -g $W/app-debug.apk 2>&1 | tail -1) $(adb install -g $W/test.apk 2>&1 | tail -1)"
adb shell appops set $P android:mock_location allow
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
if [ $PART != update ]; then
timeout 600 adb shell am instrument -w -e part $PART $P.test/com.thecarlauncher.emu.EmuTest | tee -a $O/summary.txt
adb pull /sdcard/Android/data/$P/files/emu $O/ > /dev/null
crashes screens
exit 0
fi

# 3. Random touches.
adb shell cmd package set-home-activity $P/.LauncherActivity > /dev/null
adb shell am start -W -n $P/.LauncherActivity > /dev/null
timeout 420 adb shell monkey -p $P -s 7 --throttle 50 --pct-touch 80 --pct-motion 20 --ignore-security-exceptions -v -v 4000 > $O/monkey.txt 2>&1
note "monkey: $(grep -E "Events injected|aborted" $O/monkey.txt | tr "\n" " ") touches sent: $(grep -c "Sending Touch (ACTION_DOWN)" $O/monkey.txt) failed: $(grep -c "Injection Failed" $O/monkey.txt)"
adb exec-out screencap -p > $O/90-after-monkey.png
crashes monkey
exit 0
