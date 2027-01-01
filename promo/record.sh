set -e
adb install -r android/app/build/outputs/apk/debug/*.apk
# offline: no test ads appear in the video
adb shell svc wifi disable
adb shell svc data disable
mkdir -p clips
adb logcat -c
adb logcat > /tmp/logcat.txt &
if ! "$HOME/.maestro/bin/maestro" test -e CODE="$REDEEM_CODE" promo/record.yaml; then
  echo "===== CRASH DETAILS ====="
  grep -iE -A15 "FATAL EXCEPTION|Fatal signal|lowmemorykiller|Out of memory" /tmp/logcat.txt | tail -60
  adb devices
  free -h
  exit 1
fi
ls -l clips
