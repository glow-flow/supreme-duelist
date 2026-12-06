#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

ROOT="/data/data/com.termux/files/home/supreme_duelist_repo"
BUILD="$ROOT/build"
ANDROID_JAR="/data/data/com.termux/files/usr/share/java/android.jar"
FW_RES="/system/framework/framework-res.apk"
KEYSTORE="${OD_KEYSTORE:-/data/data/com.termux/files/home/faker_ig_analytics_app/fakerig.keystore}"
KEYPASS="${OD_KEYPASS:-fakerig123}"
APK_OUT="$BUILD/OverdriveDuelist-v1.0.0.apk"
BACKUP_DIR="/sdcard/Download/07_APK_Installer"

rm -rf "$BUILD"
mkdir -p "$BUILD/gen" "$BUILD/obj" "$BUILD/dex"

echo "[1/5] Packaging resources with aapt..."
aapt package -f -m \
  -0 ogg -0 wav \
  -J "$BUILD/gen" \
  -M "$ROOT/AndroidManifest.xml" \
  -S "$ROOT/res" \
  -A "$ROOT/assets" \
  -I "$FW_RES" \
  -F "$BUILD/app.unaligned.apk"

echo "[2/5] Compiling Java 8 sources..."
find "$ROOT/src" "$BUILD/gen" -name "*.java" > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 1.8 -target 1.8 \
  -cp "$ANDROID_JAR" \
  -d "$BUILD/obj" \
  @"$BUILD/sources.txt"

echo "[3/5] Converting bytecode to DEX with d8..."
find "$BUILD/obj" -name "*.class" > "$BUILD/classes.txt"
d8 --release --min-api 26 --lib "$ANDROID_JAR" --output "$BUILD/dex" @"$BUILD/classes.txt"

echo "[4/5] Adding classes.dex and zipaligning..."
(cd "$BUILD/dex" && aapt add "$BUILD/app.unaligned.apk" classes*.dex)
zipalign -f -p 4 "$BUILD/app.unaligned.apk" "$APK_OUT"

echo "[5/5] Signing APK..."
apksigner sign \
  --ks "$KEYSTORE" \
  --ks-pass "pass:$KEYPASS" \
  --key-pass "pass:$KEYPASS" \
  --v4-signing-enabled false \
  "$APK_OUT"

apksigner verify "$APK_OUT"
SIZE_KB=$(( $(stat -c%s "$APK_OUT") / 1024 ))
echo "SUCCESS: $APK_OUT (${SIZE_KB} KB)"

mkdir -p "$BACKUP_DIR"
cp "$APK_OUT" "$BACKUP_DIR/OverdriveDuelist-v1.0.0.apk"

if [ "${1:-}" = "--install" ]; then
  echo "Installing to Redmi Note 11 via ADB pm install..."
  adb -s 127.0.0.1:5555 push "$APK_OUT" /data/local/tmp/sd_lite.apk
  adb -s 127.0.0.1:5555 shell "pm install -r -t /data/local/tmp/sd_lite.apk && rm -f /data/local/tmp/sd_lite.apk"
fi
