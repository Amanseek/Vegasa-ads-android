#!/bin/bash
# Uses the app like a new customer on the virtual phone (steps in human-steps.sh), with a time limit,
# then always packs the pictures, logs and the video into human.zip.
P=com.vegasatech.ads.demo
OUT=human
mkdir -p $OUT
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
timeout 960 bash .github/human-steps.sh 2>&1 | tee $OUT/steps-log.txt
adb exec-out run-as $P sh -c 'ls -laR cache files 2>/dev/null | head -80' > $OUT/files.txt 2>&1
# the ad video made (newest .mp4 that isn't a stock clip); names can have spaces
adb exec-out run-as $P sh -c 'f=$(ls -t cache/*/*.mp4 files/*/*.mp4 2>/dev/null | grep -v "/clips/" | head -1); cat "$f"' > $OUT/video.mp4 2>/dev/null || true
adb logcat -d -b crash > $OUT/crash.txt 2>&1
adb logcat -d -t 800 '*:E' > $OUT/errors.txt 2>&1
adb logcat -d -s VegasaAds > $OUT/vegasa-log.txt 2>&1
ls -la $OUT
cd $OUT && zip -q ../human.zip * && cd ..
