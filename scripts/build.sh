#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${SDK:?Android SDK required}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
test -f "$JAR"
rm -rf build/classes build/dex build/generated
mkdir -p build/classes build/dex build/generated build/deps
curl -fSL --retry 3 https://repo.maven.apache.org/maven2/org/java-websocket/Java-WebSocket/1.6.0/Java-WebSocket-1.6.0.jar -o build/deps/websocket.jar
curl -fSL --retry 3 https://repo.maven.apache.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar -o build/deps/slf4j.jar
"$BT/aapt2" compile --dir app/src/main/res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest app/src/main/AndroidManifest.xml --java build/generated -o build/base.apk build/res.zip
find app/src/main/java build/generated -name '*.java' ! -name KakaoListener.java > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 -classpath "$JAR:build/deps/*" -d build/classes @build/sources.txt
jar cf build/classes.jar -C build/classes .
"$BT/d8" --lib "$JAR" --min-api 30 --output build/dex build/classes.jar build/deps/websocket.jar build/deps/slf4j.jar
(cd build/dex && zip -q -j ../base.apk classes*.dex)
"$BT/zipalign" -f -p 4 build/base.apk build/aligned.apk
if [[ ! -f build/debug.keystore ]]; then
 keytool -genkeypair -noprompt -keystore build/debug.keystore -storepass android -keypass android -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -keysize 2048 -validity 3650
fi
"$BT/apksigner" sign --ks build/debug.keystore --ks-pass pass:android --key-pass pass:android --out build/Nyx-Gateway-debug.apk build/aligned.apk
"$BT/apksigner" verify --verbose build/Nyx-Gateway-debug.apk
"$BT/aapt2" dump permissions build/Nyx-Gateway-debug.apk
