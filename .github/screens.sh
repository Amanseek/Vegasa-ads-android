#!/bin/bash
# Runs on the virtual phone in GitHub: opens each screen, takes pictures and short recordings.
set -x
P=com.vegasatech.ads.demo
A=$P/com.vegasatech.ads.MainActivity
OUT=screens
mkdir -p $OUT
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
read W H < <(adb shell wm size | tail -1 | sed 's/.*: //; s/x/ /')
echo "screen $W x $H"

open() { timeout 30 adb shell am start -W -S -n $A --es screen "$1" > /dev/null; }
cap() { # retry until we get a real picture
  for t in 1 2 3 4 5; do
    timeout 20 adb wait-for-device
    timeout 20 adb exec-out screencap -p > "$1"
    [ -s "$1" ] && return 0
    sleep 3
  done
  echo "screencap failed for $1"
}
shot() { open "$1"; sleep "${2:-5}"; cap "$OUT/$1.png"; }
rec() { # rec name seconds  (then run actions)
  adb shell "screenrecord --time-limit $2 --bit-rate 6000000 /sdcard/$1.mp4" &
  RP=$!
}
recdone() { wait $RP; sleep 1; adb pull "/sdcard/$1.mp4" "$OUT/$1.mp4"; adb shell rm "/sdcard/$1.mp4"; }

adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 3; done
sleep 20
# The emulator's own home screen app sometimes freezes and its "isn't responding" box covers our screenshots
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1 || true
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
# warm up (first start is slow)
open home; sleep 12

rec wordpick 12
open onboarding3
sleep 11
recdone wordpick
shot onboarding3 9
shot onboarding4 40
for s in onboarding onboarding2 home create create-empty pick pick-carousel music making ready ready-carousel post myads myads-empty business brand editor editor-post editor-photo editor-text editor-more editor-sound make-pick story voice snap help support about plans festivals lang-hi privacy terms; do
  shot $s 6
done
# every ad design, on the ad screen
for t in price countdown greeting coupon menu newarrival review split minimal; do shot tpl-$t 6; done
shot fest-ad 6
# scrolled home
open home; sleep 6
adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/4)) 600; sleep 2
cap $OUT/home-scrolled.png
adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/4)) 600; sleep 2
cap $OUT/home-scrolled2.png
# scrolled plans
open plans; sleep 6
adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/4)) 600; sleep 2
cap $OUT/plans-scrolled.png

# Recordings: home motion (scroll, festival rail, tilt), making an ad, editor typing
open home; sleep 6
rec home-motion 14
sleep 2
adb shell input swipe $((W*2/3)) $((H/2)) $((W/3)) $((H/2)) 1500
adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/3)) 900; sleep 1
adb shell input swipe $((W*4/5)) $((H/2)) $((W/5)) $((H/2)) 900; sleep 1
adb shell input swipe $((W/3)) $((H/2)) $((W*2/3)) $((H/2+80)) 1800; sleep 2
recdone home-motion

open home; sleep 6
rec make 12
open make
recdone make

# Real AI test: make an ad with the Vegasa AI and wait for the result
open make; sleep 45; cap $OUT/make-done.png

# Real video test: voice + music + picture, saved to the gallery, then pulled back for checking
open export; sleep 30; cap $OUT/export-progress.png; sleep 120
adb exec-out run-as $P sh -c 'cat cache/share/*.mp4' > $OUT/exported.mp4 || true
adb logcat -d -s VegasaAds > $OUT/vegasa-log.txt 2>&1
cap $OUT/export-done.png

open onboarding; sleep 4
rec onboarding-motion 8
sleep 1; adb shell input swipe $((W/2)) $((H/4)) $((W/2+60)) $((H/4+60)) 1500
recdone onboarding-motion

adb logcat -d -b crash > $OUT/crash.txt 2>&1
adb logcat -d -t 400 '*:E' > $OUT/errors.txt 2>&1
ls -la $OUT
cd $OUT && zip -q ../screens.zip * && cd ..
