#!/usr/bin/env bash
# Compila la APK sin Gradle: aapt2 + javac + d8 + zipalign + apksigner.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
OUT=build
APK=IPTV-TV.apk

rm -rf "$OUT" && mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "» Recursos"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml \
    -A assets \
    --min-sdk-version 21 --target-sdk-version 34 \
    --version-code 17 --version-name 1.7.0 \
    --java "$OUT/gen" -o "$OUT/base.apk" "$OUT/res.zip"

echo "» Java"
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 \
    -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d "$OUT/classes" \
    $(find src "$OUT/gen" -name '*.java')

echo "» DEX"
"$BT/d8" --release --min-api 21 --lib "$JAR" --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')

echo "» Empaquetado"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -j ../unsigned.apk classes.dex)
"$BT/zipalign" -p -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f release.jks ]; then
    keytool -genkeypair -keystore release.jks -alias iptv -keyalg RSA -keysize 2048 \
        -validity 10000 -storepass android -keypass android -dname "CN=IPTV TV" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks release.jks --ks-pass pass:android --key-pass pass:android \
    --out "$APK" "$OUT/aligned.apk"
"$BT/apksigner" verify "$APK"
echo "✔ $APK ($(du -h "$APK" | cut -f1))"
