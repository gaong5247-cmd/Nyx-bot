#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${SDK:?Android SDK required}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
test -f "$JAR"
mkdir -p build/classes build/dex
rm -rf build/classes build/dex
mkdir -p build/classes build/dex
"$BT/aapt2" compile --dir app/src/main/res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest app/src/main/AndroidManifest.xml -o build/base.apk build/res.zip
find app/src/main/java -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 -classpath "$JAR" -d build/classes @build/sources.txt
jar cf build/classes.jar -C build/classes .
"$BT/d8" --lib "$JAR" --min-api 26 --output build/dex build/classes.jar
(cd build/dex && zip -q -j ../base.apk classes*.dex)
"$BT/zipalign" -f -p 4 build/base.apk build/aligned.apk
if [[ ! -f build/debug.keystore ]]; then
 keytool -genkeypair -noprompt -keystore build/debug.keystore -storepass android -keypass android -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -keysize 2048 -validity 3650
fi
"$BT/apksigner" sign --ks build/debug.keystore --ks-pass pass:android --key-pass pass:android --out build/Nyx-Bot-debug.apk build/aligned.apk
"$BT/apksigner" verify --verbose build/Nyx-Bot-debug.apk
