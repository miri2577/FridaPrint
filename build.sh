#!/bin/bash
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Bitte Android SDK angeben}"
BT="${BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}"
SDK="$ANDROID_HOME/platforms/android-35/android.jar"
OUT="${OUT:-$PWD/build}"
KEY="${KEYSTORE:-$HOME/.android/fridaprint.p12}"
mkdir -p "$OUT"
tmp=$(mktemp -d "$OUT/tmp.XXXXXX")
mkdir -p "$tmp/classes" "$tmp/dex"
"$BT/aapt2" compile --dir res -o "$tmp/res.zip"
"$BT/aapt2" link -I "$SDK" --manifest AndroidManifest.xml -A assets -o "$tmp/base.apk" "$tmp/res.zip"
if [ -n "${ECJ:-}" ]; then
  java -jar "$ECJ" -proc:none -source 1.8 -target 1.8 -encoding UTF-8 -classpath "$SDK" -d "$tmp/classes" src/*.java
else
  javac -source 8 -target 8 -encoding UTF-8 -classpath "$SDK" -d "$tmp/classes" src/*.java
fi
"$BT/d8" --min-api 28 --lib "$SDK" --output "$tmp/dex" "$tmp"/classes/de/fridaprint/atelier/*.class
zip -jq "$tmp/base.apk" "$tmp/dex/classes.dex"
"$BT/zipalign" -f -p 4 "$tmp/base.apk" "$tmp/aligned.apk"
if [ "${1:-}" = "--unsigned" ]; then
  mv "$tmp/aligned.apk" "$OUT/FridaPrint-unsigned.apk"
  exit 0
fi
mkdir -p "$(dirname "$KEY")"
if [ ! -f "$KEY" ]; then
  if [ -z "${FRIDAPRINT_PASS:-}" ]; then export FRIDAPRINT_PASS=$(openssl rand -hex 24); (umask 077; printf '%s' "$FRIDAPRINT_PASS" > "$KEY.pass"); fi
  keytool -genkeypair -alias fridaprint -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Frida Print Local Build" -keystore "$KEY" -storetype PKCS12 -storepass:env FRIDAPRINT_PASS
fi
if [ -z "${FRIDAPRINT_PASS:-}" ]; then export FRIDAPRINT_PASS=$(cat "$KEY.pass"); fi
"$BT/apksigner" sign --ks "$KEY" --ks-pass env:FRIDAPRINT_PASS --out "$OUT/FridaPrint.apk" "$tmp/aligned.apk"
"$BT/apksigner" verify --verbose "$OUT/FridaPrint.apk"
