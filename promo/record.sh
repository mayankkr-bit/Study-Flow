set -e
adb install -r android/app/build/outputs/apk/debug/*.apk
# offline: no test ads appear in the video
adb shell svc wifi disable
adb shell svc data disable
mkdir -p clips
"$HOME/.maestro/bin/maestro" test -e CODE="$REDEEM_CODE" promo/record.yaml
ls -l clips
