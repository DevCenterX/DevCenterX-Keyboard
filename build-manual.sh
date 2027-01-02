#!/bin/bash
set -euo pipefail
export LANG=C.UTF-8
ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/35.0.0"
JAVA_HOME="${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"
export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"
OUT="$ROOT/build/manual"
rm -rf "$OUT"; mkdir -p "$OUT/res" "$OUT/classes" "$OUT/dex"
# Recursos
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$OUT/res.zip"
sed 's/<manifest /<manifest package="com.devcenterx.teclado" /' "$ROOT/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$SDK/platforms/android-36/android.jar" \
  --manifest "$OUT/AndroidManifest.xml" \
  --java "$OUT" --min-sdk-version 26 --target-sdk-version 35 \
  --version-code 60100 --version-name 6.1.0 "$OUT/res.zip"
# Java
find "$ROOT/app/src/main/java" -name '*.java' > "$OUT/sources.txt"
echo "$OUT/com/devcenterx/teclado/R.java" >> "$OUT/sources.txt"
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 17 -target 17 \
  -cp "$SDK/platforms/android-36/android.jar" -d "$OUT/classes" @"$OUT/sources.txt"
# Dex
"$BT/d8" --min-api 26 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex
# Alinear y firmar (clave debug local del proyecto, no publicar)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
if [ ! -f "$ROOT/debug.keystore" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$ROOT/debug.keystore" -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=DevCenterX Teclado Debug,O=DevCenterX,C=MX" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$ROOT/debug.keystore" --ks-pass pass:android \
  --ks-key-alias androiddebugkey --key-pass pass:android \
  --out "$ROOT/DevCenterX-Teclado.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "$ROOT/DevCenterX-Teclado.apk"
"$BT/aapt" dump badging "$ROOT/DevCenterX-Teclado.apk" | head -n 12
ls -lh "$ROOT/DevCenterX-Teclado.apk"
sha256sum "$ROOT/DevCenterX-Teclado.apk"
