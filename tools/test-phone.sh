#!/usr/bin/env bash
# Build a side-by-side Android test app. Never use the release signing key.
set -euo pipefail
cd "$(dirname "$0")/.."
case "${1:-}" in
  ""|--install|--wifi|--prepare) ;;
  *) echo "Aufruf: $0 [--prepare|--install|--wifi]" >&2; exit 2 ;;
esac
out="$PWD/build/phone-test"
mkdir -p "$out"
stage=$(mktemp -d "$out/source.XXXXXX")
trap 'rm -rf -- "$stage"' EXIT
cp -R src assets res build.sh "$stage/"
sed -e 's/package="de.fridaprint.atelier"/package="de.fridaprint.atelier.test"/' \
    -e 's/android:name="\./android:name="de.fridaprint.atelier./g' \
    -e 's/de\.fridaprint\.atelier\.pic/de.fridaprint.atelier.test.pic/g' \
    -e 's/android:label="Frida Print"/android:label="Frida Print Test"/' \
    AndroidManifest.xml > "$stage/AndroidManifest.xml"
sed -i 's/"de.fridaprint.atelier.pic"/"de.fridaprint.atelier.test.pic"/' "$stage/src/PictureProvider.java"
sed -i 's/new Updates(Atelier.this,worker).open()/report("Testversion","Updates sind in der Testversion deaktiviert.")/' "$stage/src/Atelier.java"
if [[ ${1:-} == --prepare ]]; then
    cp "$stage/AndroidManifest.xml" "$out/TestManifest.xml"
    grep -q 'AUTHORITY="de.fridaprint.atelier.test.pic"' "$stage/src/PictureProvider.java"
    exit
fi
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
if [[ ! -f $ANDROID_HOME/platforms/android-35/android.jar || ! -x $ANDROID_HOME/build-tools/35.0.0/d8 ]]; then
    manager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
    if [[ ! -x $manager ]]; then
        export ANDROID_HOME="$PWD/build/test-sdk"
        manager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
    fi
    if [[ ! -x $manager ]]; then
        echo "Für den lokalen Test fehlen Android SDK und Build Tools. Download von Google nach build/test-sdk."
        read -r -p "Android-Werkzeuge herunterladen? [j/N] " answer
        [[ $answer == [jJyY] ]] || exit 1
        curl --fail --location --retry 2 -o "$stage/sdk.zip" https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
        (cd "$stage" && echo '7ec965280a073311c339e571cd5de778b9975026cfcbe79f2b1cdcb1e15317ee  sdk.zip' | sha256sum -c -)
        unzip -q "$stage/sdk.zip" -d "$stage"
        mkdir -p "$ANDROID_HOME/cmdline-tools"
        mv -T "$stage/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
    fi
    if [[ ! -f $ANDROID_HOME/platforms/android-35/android.jar || ! -x $ANDROID_HOME/build-tools/35.0.0/d8 ]]; then
        "$manager" --sdk_root="$ANDROID_HOME" --install 'platforms;android-35' 'build-tools;35.0.0'
    fi
fi
unset FRIDAPRINT_PASS ECJ
export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export KEYSTORE="$out/test.p12" OUT="$stage/build"
bash "$stage/build.sh"
"$BUILD_TOOLS/aapt2" dump badging "$OUT/FridaPrint.apk" > "$stage/badging"
grep -q "^package: name='de.fridaprint.atelier.test'" "$stage/badging"
apk="$out/FridaPrint-Test.apk"
mv "$OUT/FridaPrint.apk" "$apk"
echo "Test-APK: $apk"
if [[ ${1:-} == --wifi ]]; then
    echo "Handy und PC ins gleiche WLAN bringen. Auf dem Handy Entwickleroptionen → WLAN-Debugging öffnen."
    echo "Bei der ersten Verbindung „Gerät mit Kopplungscode koppeln“ wählen."
    read_endpoint() {
        local prompt=$1 value port
        while read -r -p "$prompt" value; do
            if [[ -z $value && $2 == optional ]]; then return 0; fi
            if [[ $value =~ ^([0-9]{1,3}\.){3}[0-9]{1,3}:([0-9]{1,5})$ ]]; then
                port=${BASH_REMATCH[2]}
                if ((10#$port >= 1 && 10#$port <= 65535)) &&
                    python3 -c 'import ipaddress,sys; ipaddress.IPv4Address(sys.argv[1])' "${value%:*}" 2>/dev/null; then
                    printf '%s' "$value"
                    return 0
                fi
            fi
            echo "Bitte die vollständige IPv4-Adresse mit Port eingeben, z. B. 192.168.1.20:41235." >&2
        done
        return 1
    }
    pairing=$(read_endpoint "IP:Port aus dem Kopplungsfenster (bei bestehender Kopplung leer lassen): " optional)
    if [[ -n $pairing ]]; then
        read -r -s -p "Sechsstelliger Kopplungscode: " code
        echo
        if [[ ! $code =~ ^[0-9]{6}$ ]] || ! printf '%s\n' "$code" | timeout 25 adb pair "$pairing" | grep -F 'Successfully paired' >/dev/null; then
            echo "Kopplung fehlgeschlagen. Prüfe das WLAN und öffne das Kopplungsfenster erneut." >&2
            exit 1
        fi
        unset code
        echo "Kopplung erfolgreich."
    fi
    while true; do
        endpoint=$(read_endpoint "IP:Port von der Hauptseite WLAN-Debugging (Verbindungsport): " required)
        [[ $endpoint != "$pairing" ]] && break
        echo "Das ist der Kopplungsport. Schließe das Kopplungsfenster und lies den Port auf der Hauptseite ab."
    done
    timeout 20 adb connect "$endpoint" || { echo "Handy nicht erreichbar. Prüfe das WLAN und den Verbindungsport." >&2; exit 1; }
    target=(-s "$endpoint")
elif [[ ${1:-} == --install ]]; then
    target=(-d)
else
    exit 0
fi
adb "${target[@]}" get-state | grep -qx device
adb "${target[@]}" install -r "$apk"
adb "${target[@]}" shell am start -n de.fridaprint.atelier.test/de.fridaprint.atelier.Atelier
