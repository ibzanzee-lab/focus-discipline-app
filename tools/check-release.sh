#!/usr/bin/env bash
# Runs on the CI emulator. Using a throwaway key made here (never the real one), checks that:
#   * the signing script refuses a key that is not the FDX key
#   * the release build installs over an earlier build with the same key and keeps saved plans
#   * version 0.4.0 stays installed and working beside it
#
# Usage: tools/check-release.sh unsigned-release.apk fdx-0.4.0.apk
set -euo pipefail

unsigned=$1
previous=$2
app=com.fdxdiscipline.app
old=com.isaacthevibecoder.focusdiscipline
apksigner=$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -n 1)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

fail() { echo "FAIL: $*" >&2; exit 1; }

# Output is captured before it is searched: "grep -q" at the end of a pipe can stop the
# command early and report a failure that did not happen.

# Prints what is on screen, as XML.
screen() {
    local out
    for attempt in 1 2 3 4 5; do
        out=$(adb shell uiautomator dump /sdcard/window.xml 2>&1 || true)
        if [[ $out == *"dumped to"* ]]; then
            adb shell cat /sdcard/window.xml
            return 0
        fi
        sleep 3
    done
    fail "could not read the screen"
}

# Taps the first thing on screen whose text is exactly this.
tap() {
    local node x1 y1 x2 y2
    node=$(screen | grep -o "text=\"$1\"[^>]*bounds=\"\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]\"" |
        sed -n 1p) || fail "'$1' is not on screen"
    read -r x1 y1 x2 y2 <<< "$(grep -o 'bounds=.*' <<< "$node" | grep -o '[0-9]\+' | tr '\n' ' ')"
    adb shell input tap $(((x1 + x2) / 2)) $(((y1 + y2) / 2))
}

installed() {
    local list
    list=$(adb shell pm list packages | tr -d '\r')
    grep -qx "package:$1" <<< "$list"
}

launch() {
    local out
    out=$(adb shell am start -W -n "$1/$2")
    grep -q "Status: ok" <<< "$out" || fail "$1 did not start"
    sleep 8
    adb shell pidof "$1" > /dev/null || fail "$1 stopped after starting"
}

# With a space inside, as a password may have.
export KEYSTORE_PASSWORD="throwaway pass-word"
keytool -genkeypair -storetype PKCS12 -keystore "$work/throwaway.p12" -alias fdx \
    -keyalg RSA -keysize 2048 -validity 1 -dname "CN=throwaway" -storepass:env KEYSTORE_PASSWORD
KEYSTORE_BASE64=$(base64 -w0 "$work/throwaway.p12")
export KEYSTORE_BASE64

echo "== A key that is not the FDX key is refused"
if tools/sign-release.sh "$unsigned" "$work/refused.apk" > "$work/refused.log" 2>&1; then
    fail "signed with the wrong key"
fi
cat "$work/refused.log"
grep -q "not the FDX signing key" "$work/refused.log" || fail "refused for some other reason"
test ! -e "$work/refused.apk" || fail "left a wrongly signed APK behind"

keytool -exportcert -keystore "$work/throwaway.p12" -alias fdx -storepass:env KEYSTORE_PASSWORD |
    sha256sum | cut -d' ' -f1 > "$work/throwaway.sha256"
# The extra new line stands for one picked up when a secret is pasted.
KEYSTORE_PASSWORD="$KEYSTORE_PASSWORD"$'\n' EXPECTED_CERT_FILE="$work/throwaway.sha256" \
    tools/sign-release.sh "$unsigned" "$work/release.apk"
for apk in app/build/outputs/apk/debug/app-debug.apk \
    app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk; do
    "$apksigner" sign --ks "$work/throwaway.p12" --ks-key-alias fdx \
        --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEYSTORE_PASSWORD \
        --out "$work/$(basename "$apk")" "$apk"
done

adb uninstall "$app.test" > /dev/null 2>&1 || true
adb uninstall "$app" > /dev/null 2>&1 || true
adb uninstall "$old" > /dev/null 2>&1 || true
adb logcat -b crash -c

echo "== Version 0.4.0 is on the phone first"
adb install "$previous"
launch "$old" .MainActivity

echo "== Install the new app, save a plan, then update it with the release build"
adb install -t "$work/app-debug.apk"
adb install -t "$work/app-debug-androidTest.apk"
adb shell am instrument -w -e restartStep save -e class "$app.RestartTest" \
    "$app.test/androidx.test.runner.AndroidJUnitRunner" | tee "$work/save.log"
grep -q "OK (1 test)" "$work/save.log" || fail "could not save a plan"
adb uninstall "$app.test"
adb shell am force-stop "$app"
adb install -r "$work/release.apk"

flags=$(adb shell dumpsys package "$app" | grep -E '[fF]lags=\[') || fail "no package flags"
if grep -q DEBUGGABLE <<< "$flags"; then fail "the installed app is not the release build"; fi

launch "$app" .MainActivity
tap Planner
sleep 3
screen > "$work/planner.xml"
grep -q "Saved before closing" "$work/planner.xml" || fail "the saved plan is missing after the update"
echo "The saved plan is still there after the update."

echo "== Version 0.4.0 is still there"
installed "$old" || fail "0.4.0 was removed"
installed "$app" || fail "the new app is not installed"
info=$(adb shell dumpsys package "$old")
grep -q "versionName=0.4.0" <<< "$info" || fail "0.4.0 was changed"
launch "$old" .MainActivity
launch "$app" .MainActivity
if adb logcat -b crash -d | grep -E "$app|$old"; then fail "an app crashed"; fi
echo "Both apps are installed and start."
