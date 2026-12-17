#!/bin/bash
# The customer's steps (run by human.sh with a time limit)
set -x
P=com.vegasatech.ads.demo
OUT=human
read W H < <(adb shell wm size | tail -1 | sed 's/.*: //; s/x/ /')
N=0
cap() { N=$((N+1)); f=$(printf "%s/%02d-%s.png" $OUT $N "$1"); for t in 1 2 3; do timeout 20 adb exec-out screencap -p > "$f"; [ -s "$f" ] && return; sleep 2; done; }
# the screen's words and buttons (also kept in /tmp/ui.xml); an old file is removed first so a failed read is not mistaken for the screen
dump() { adb shell rm -f /sdcard/ui.xml; timeout 25 adb shell uiautomator dump /sdcard/ui.xml >> $OUT/dump-log.txt 2>&1; timeout 20 adb shell cat /sdcard/ui.xml 2>/dev/null > /tmp/ui.xml; cat /tmp/ui.xml; }
NF=0
has() { dump | grep -q -i -- "$1"; }
# tap the middle of the first thing on screen whose words contain $1
# the virtual phone's own apps sometimes freeze and show "… isn't responding" on top of ours: answer it with Wait
unfreeze() { if grep -q "isn.t responding" /tmp/ui.xml 2>/dev/null; then echo "closing a frozen-app popup"; tap1 "Wait" || adb shell input keyevent 4; sleep 2; fi; }
tap() { for try in 1 2 3 4 5; do tap1 "$1" && return 0; unfreeze; sleep 3; done; return 1; }
tap1() {
  local b=$(dump | python3 -c '
import sys,re,html
x=sys.stdin.read(); w=sys.argv[1].lower()
for m in re.finditer(r"<node [^>]*>", x):
    n=m.group(0); g=lambda a: html.unescape((re.search(a+r"=\"([^\"]*)\"",n) or [None,""])[1] if re.search(a+r"=\"([^\"]*)\"",n) else "")
    t=g("text"); d=g("content-desc"); rid=g("resource-id")
    if w in t.lower() or w==d.lower() or w==rid.lower() or rid.lower().startswith(w):
        a=list(map(int,re.findall(r"\d+",re.search(r"bounds=\"([^\"]*)\"",n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break' "$1")
  if [ -z "$b" ]; then echo "NOT FOUND: $1"; NF=$((NF+1)); cp /tmp/ui.xml "$OUT/notfound-$NF.xml" 2>/dev/null; return 1; fi
  adb shell input tap $b; sleep 1.2
}
waitfor() { for i in $(seq 1 ${2:-60}); do has "$1" && return 0; unfreeze; sleep 2; done; echo "TIMED OUT waiting for: $1"; return 1; }
typeit() { adb shell input text "$(echo "$1" | sed 's/ /%s/g')"; sleep 1; }

adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 3; done
sleep 15
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
# The screen reader used by the test waits for the screen to be still; endless animations never let it, so animations are turned off
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 0; done
adb logcat -c

# 1) First open
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 10
cap welcome
tap "Make my first ad"; sleep 2
cap what-for
# 2) What they want: the price, the name and the place are left out on purpose, so the AI has to ask
# A push with [english] in its message types in English (for store screenshots)
if git log -1 --pretty=%B | grep -q '\[english\]'; then WANT="New mango shake at my juice corner"; else WANT="Mere juice corner ka naya mango shake"; fi
typeit "$WANT"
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
print(next((t for t in ts if t.endswith("?")), "") or next((t for t in ts if t.endswith(".") and "right thing" not in t), ""))')
  echo "Q$k: $Q" | tee -a $OUT/timings.txt
  case "$(echo "$Q" | tr A-Z a-z)" in
    *whatsapp*|*number*) A="9876543210";;
    *called*|*name*) A="Sharma Juice Corner";;
    *where*|*place*|*landmark*) A="Near bus stand Pathankot";;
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
tap "I like this one"
waitfor "Pick the music" 20; cap music
adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*30/100)) 400; sleep 2; cap music-scrolled
tap "Make my video"; T2=$(date +%s)
sleep 8; cap video-making-8s
sleep 20; cap video-making-28s
sleep 30; cap video-making-58s
waitfor "is ready" 300
echo "Video took $(( $(date +%s) - T2 )) seconds" | tee -a $OUT/timings.txt
sleep 3; cap ready
sleep 5; cap ready-playing
# change the ad from "Want to change anything?"
adb shell input swipe $((W/2)) $((H*70/100)) $((W/2)) $((H*30/100)) 400; sleep 2; cap ready-change
tap "change-style"; sleep 3; cap edit-style
tap "look-festive"; sleep 3; cap edit-festive
tap "look-elegant"; sleep 3; cap edit-elegant
adb shell input keyevent 4; sleep 2
tap "tile-Words"; sleep 2; cap edit-words
adb shell input keyevent 4; sleep 2
tap "New words"; sleep 12; cap edit-new-words
tap "Save changes"; sleep 3; cap ready-after-edit
tap "Post now"; sleep 3; cap post
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
# back in the app (opening it again only brings it to the front if Back went too far)
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 3
tap "Home"; sleep 2
cap home-after
# second ad from the new Home: type (no Esc: on Android it means Back and closes the app)
tap "ask" || adb shell input tap $((W/2)) $((H*45/100)); sleep 1
typeit "Diwali sale 20 percent off"; sleep 2; cap home-typed
adb shell input keyevent 4; sleep 2; cap home-compact
tap "kind-reel"; sleep 2; cap home-change
tap "premium"; sleep 2; cap home-premium; tap "normal"; sleep 1
tap "My ads"; sleep 3; cap my-ads
adb shell input tap $((W/4)) $((H*40/100)); sleep 3; cap ad-page
tap "Get every size"; sleep 4; cap every-size
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 3
tap "Business"; sleep 3; cap business
tap "Brand kit"; sleep 3; cap brand-kit
adb shell input keyevent 4; sleep 2
tap "What customers say"; sleep 3; cap reviews

adb shell input keyevent 4; sleep 2
tap "See Pro plans" && { sleep 3; cap plans; adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*30/100)) 400; sleep 2; cap plans-more; }
