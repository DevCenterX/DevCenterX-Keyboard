#!/bin/bash
# Compila y firma (clave debug local) el APK sin Gradle.
# Requiere JDK 17 y Android SDK con platforms;android-36 y build-tools;35.0.0.
set -euo pipefail
export LANG=C.UTF-8
ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/workspace/devcenterx-blockmap/tools/android-sdk}}"
BT="$SDK/build-tools/35.0.0"
if [ -z "${JAVA_HOME:-}" ] && [ -d "$HOME/workspace/devcenterx-blockmap/tools/jdk17" ]; then
  JAVA_HOME="$HOME/workspace/devcenterx-blockmap/tools/jdk17"
  export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"
fi
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
KEYTOOL="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
OUT="$ROOT/build/manual"
rm -rf "$OUT"; mkdir -p "$OUT/res" "$OUT/classes" "$OUT/dex"
# Fondo Matrix: en el repo va como .b64 (texto), aquí se materializa el JPG.
FONDO="$ROOT/app/src/main/res/drawable-nodpi/fondo_matrix.jpg"
if [ ! -f "$FONDO" ] && [ -f "$FONDO.b64" ]; then
  base64 -d "$FONDO.b64" > "$FONDO"
fi
# Recursos
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$OUT/res.zip"
sed 's/<manifest /<manifest package="com.devcenterx.teclado" /' "$ROOT/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$SDK/platforms/android-36/android.jar" \
  --manifest "$OUT/AndroidManifest.xml" \
  --java "$OUT" --min-sdk-version 26 --target-sdk-version 35 \
  --version-code 50000 --version-name 5.0.0 "$OUT/res.zip"
# Java
find "$ROOT/app/src/main/java" -name '*.java' > "$OUT/sources.txt"
echo "$OUT/com/devcenterx/teclado/R.java" >> "$OUT/sources.txt"
"$JAVAC" -encoding UTF-8 -source 17 -target 17 \
  -cp "$SDK/platforms/android-36/android.jar" -d "$OUT/classes" @"$OUT/sources.txt"
# Dex
"$BT/d8" --min-api 26 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex
# Alinear y firmar (clave debug local del proyecto, no publicar)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
if [ ! -f "$ROOT/debug.keystore" ]; then
  "$KEYTOOL" -genkeypair -keystore "$ROOT/debug.keystore" -storepass android \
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
