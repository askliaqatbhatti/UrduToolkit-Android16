#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="/home/antigravity/UrduToolkit"
APP_DIR="$PROJECT_DIR/app/src/main"
BUILD_DIR="$PROJECT_DIR/build"
SDK="/opt/android-sdk"
BT="$SDK/build-tools/35.0.0"
PLATFORM_JAR="$SDK/platforms/android-36/android.jar"
KEYSTORE_DIR="$PROJECT_DIR/keystore"
KEYSTORE="$KEYSTORE_DIR/urdutoolkit.jks"
APK_OUT="$PROJECT_DIR/UrduToolkit-Android16.apk"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled_res" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$KEYSTORE_DIR"

echo "==> 1. Compiling resources with aapt2..."
"$BT/aapt2" compile --dir "$APP_DIR/res" -o "$BUILD_DIR/compiled_res.zip"

echo "==> 2. Linking resources & generating R.java..."
"$BT/aapt2" link \
    -I "$PLATFORM_JAR" \
    --manifest "$APP_DIR/AndroidManifest.xml" \
    --java "$BUILD_DIR/gen" \
    --min-sdk-version 26 \
    --target-sdk-version 36 \
    --version-code 1 \
    --version-name "1.0.0" \
    --auto-add-overlay \
    -o "$BUILD_DIR/unsigned_base.apk" \
    "$BUILD_DIR/compiled_res.zip"

echo "==> 3. Compiling Java sources..."
find "$APP_DIR/java" "$BUILD_DIR/gen" -name "*.java" > "$BUILD_DIR/sources.txt"
javac --release 11 \
    -encoding UTF-8 \
    -classpath "$PLATFORM_JAR" \
    -d "$BUILD_DIR/classes" \
    @"$BUILD_DIR/sources.txt"

echo "==> 4. Converting bytecode to DEX with d8..."
find "$BUILD_DIR/classes" -name "*.class" > "$BUILD_DIR/classes.txt"
"$BT/d8" \
    --release \
    --min-api 26 \
    --lib "$PLATFORM_JAR" \
    --output "$BUILD_DIR/dex" \
    $(cat "$BUILD_DIR/classes.txt")

echo "==> 5. Packaging classes.dex into APK..."
cp "$BUILD_DIR/unsigned_base.apk" "$BUILD_DIR/unsigned.apk"
(cd "$BUILD_DIR/dex" && zip -q -j "$BUILD_DIR/unsigned.apk" classes.dex)

echo "==> 6. Zip-aligning APK (4-byte / 16KB safe)..."
"$BT/zipalign" -f -p 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

echo "==> 7. Generating release keystore (if missing)..."
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias urdutoolkit \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass android123 \
        -keypass android123 \
        -dname "CN=Urdu Toolkit, OU=Mobile, O=Antigravity, L=Lahore, ST=Punjab, C=PK"
fi

echo "==> 8. Signing APK (v1 + v2 + v3 schemes)..."
"$BT/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-key-alias urdutoolkit \
    --ks-pass pass:android123 \
    --key-pass pass:android123 \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$APK_OUT" \
    "$BUILD_DIR/aligned.apk"

echo "==> 9. Verifying APK signature and manifest badging..."
"$BT/apksigner" verify --verbose "$APK_OUT"
"$BT/aapt2" dump badging "$APK_OUT" | head -n 30
ls -lh "$APK_OUT"
echo "DONE: $APK_OUT"
