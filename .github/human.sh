#!/bin/bash
# Uses the app like a new customer on the virtual phone: first open, types what they want, answers the AI's questions,
# makes a video ad with real AI, picks music, waits for the video. A picture at every step (human/NN-name.png).
set -x
P=com.vegasatech.ads.demo
OUT=human
mkdir -p $OUT
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
read W H < <(adb shell wm size | tail -1 | sed 's/.*: //; s/x/ /')
N=0
cap() { N=$((N+1)); f=$(printf "%s/%02d-%s.png" $OUT $N "$1"); for t in 1 2 3; do timeout 20 adb exec-out screencap -p > "$f"; [ -s "$f" ] && return; sleep 2; done; }
dump() { timeout 20 adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; timeout 20 adb shell cat /sdcard/ui.xml 2>/dev/null; }
has() { dump | grep -q -i -- "$1"; }
# tap the middle of the first thing on screen whose words contain $1
tap() {
  local b=$(dump | python3 -c '
import sys,re,html
x=sys.stdin.read(); w=sys.argv[1].lower()
for m in re.finditer(r"<node [^>]*>", x):
    n=m.group(0); t=html.unescape(re.search(r"text=\"([^\"]*)\"",n).group(1)); d=html.unescape(re.search(r"content-desc=\"([^\"]*)\"",n).group(1))
    if w in t.lower() or w==d.lower():
        a=list(map(int,re.findall(r"\d+",re.search(r"bounds=\"([^\"]*)\"",n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break' "$1")
  if [ -z "$b" ]; then echo "NOT FOUND: $1"; return 1; fi
  adb shell input tap $b; sleep 1.2
}
waitfor() { for i in $(seq 1 ${2:-60}); do has "$1" && return 0; sleep 2; done; echo "TIMED OUT waiting for: $1"; return 1; }
typeit() { adb shell input text "$(echo "$1" | sed 's/ /%s/g')"; sleep 1; }

adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 3; done
sleep 15
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1 || true
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
adb logcat -c

# 1) First open
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 10
cap welcome
tap "Make my first ad"; sleep 2
cap what-for
# 2) What they want: the price, the name and the place are left out on purpose, so the AI has to ask
typeit "Mere juice corner ka naya mango shake"
cap typed
adb shell input keyevent 111; sleep 1    # hide the keyboard (Esc)
tap "Next"; T0=$(date +%s)
sleep 2; cap reading
waitfor "Question\|quick question\|What should" 30
echo "Reading took $(( $(date +%s) - T0 )) seconds" | tee $OUT/timings.txt
# 3) Answer each question by typing, the way a customer would
for k in 1 2 3 4; do
  has "What should" && break
  cap question-$k
  Q=$(dump | python3 -c '
import sys,re,html
x=sys.stdin.read(); ts=[html.unescape(t) for t in re.findall(r"text=\"([^\"]+)\"",x)]
print(next((t for t in ts if t.endswith("?") or t.endswith(".")), ""))')
  echo "Q$k: $Q" | tee -a $OUT/timings.txt
  case "$(echo "$Q" | tr A-Z a-z)" in
    *whatsapp*|*number*) A="9876543210";;
    *called*|*name*) A="Sharma Juice Corner";;
    *where*|*place*|*shop?*) A="Near bus stand Pathankot";;
    *price*|*cost*|*rate*) A="Rs 60";;
    *) A="Rs 60, fresh mangoes";;
  esac
  typeit "$A"; cap answer-$k
  adb shell input keyevent 111; sleep 1
  tap "Next" || tap "Make my ads"
  sleep 2
done
waitfor "What should" 10
cap what-to-make
tap "Video ad"; tap "3 scenes"
cap chosen
tap "Make my ads"; T1=$(date +%s)
sleep 4; cap making-4s
sleep 10; cap making-14s
sleep 12; cap making-26s
waitfor "Which one do" 90
echo "Making 3 ads took $(( $(date +%s) - T1 )) seconds" | tee -a $OUT/timings.txt
cap pick-1
adb shell input swipe $((W*4/5)) $((H/2)) $((W/5)) $((H/2)) 400; sleep 2; cap pick-2
adb shell input swipe $((W*4/5)) $((H/2)) $((W/5)) $((H/2)) 400; sleep 2; cap pick-3
adb shell input swipe $((W/5)) $((H/2)) $((W*4/5)) $((H/2)) 400; sleep 1
adb shell input swipe $((W/5)) $((H/2)) $((W*4/5)) $((H/2)) 400; sleep 2
tap "Use this one"
waitfor "Pick the music" 20; cap music
tap "Make my video"; T2=$(date +%s)
sleep 8; cap video-making-8s
sleep 20; cap video-making-28s
waitfor "is ready" 150
echo "Video took $(( $(date +%s) - T2 )) seconds" | tee -a $OUT/timings.txt
sleep 3; cap ready
sleep 5; cap ready-playing
tap "Post it"; sleep 3; cap post
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 3
cap home-after

adb exec-out run-as $P sh -c 'ls -la cache/share cache/video files 2>/dev/null' > $OUT/files.txt 2>&1
adb exec-out run-as $P sh -c 'cat $(ls -t cache/*/*.mp4 2>/dev/null | head -1)' > $OUT/video.mp4 2>/dev/null || true
adb logcat -d -b crash > $OUT/crash.txt 2>&1
adb logcat -d -t 600 '*:E' > $OUT/errors.txt 2>&1
adb logcat -d -s VegasaAds > $OUT/vegasa-log.txt 2>&1
ls -la $OUT
cd $OUT && zip -q ../human.zip * && cd ..
