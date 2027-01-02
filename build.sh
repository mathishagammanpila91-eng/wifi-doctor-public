#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-/tmp/wifi-sdk}"
BT="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/android-16}"
JDK="${JAVA_HOME:-/tmp/wifi-jdk}"; export JAVA_HOME="$JDK" PATH="$JDK/bin:$PATH"
API="$SDK/platforms/android-36/android.jar"
mkdir -p out/{gen,classes,dex,test}
rm -rf out/classes out/gen out/test
mkdir -p out/{classes,gen,test}
rm -f out/{unsigned,aligned}.apk out/dex/*.dex
"$JDK/bin/javac" --release 17 -d out/test src/com/vector/wifidoctor/{Core,AdvancedCore,LanPathCore}.java tests/{CoreTest,AdvancedTest,LanPathTest}.java
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.CoreTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.AdvancedTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.LanPathTest
python3 -B tests/test_lan_server.py
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -I "$API" --manifest AndroidManifest.xml -A LICENSES --java out/gen -o out/unsigned.apk out/res.zip
"$JDK/bin/javac" --release 17 -cp "$API" -d out/classes $(find src out/gen -name '*.java')
"$JDK/bin/javac" --release 17 -cp "$API:out/classes" -d out/test tests/SpeedScaleTest.java
"$JDK/bin/java" -cp "out/test:$API:out/classes" com.vector.wifidoctor.SpeedScaleTest
"$BT/d8" --min-api 30 --lib "$API" --output out/dex $(find out/classes -name '*.class')
(cd out/dex && zip -q -0 ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk
# Private test signing key stays on build computer; never shipped in source archive.
KEY="${SIGNING_KEYSTORE:-.signing/test-signing.p12}"
if [ ! -f "$KEY" ]; then "$JDK/bin/keytool" -genkeypair -storetype PKCS12 -keystore "$KEY" -storepass android -keypass android -alias testkey -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Wi-Fi Doctor Test Build,O=Personal Android App"; fi
"$BT/apksigner" sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --ks-key-alias testkey --out WiFiDoctor.apk out/aligned.apk
"$BT/apksigner" verify --verbose --print-certs WiFiDoctor.apk
"$BT/zipalign" -c 4 WiFiDoctor.apk
"$BT/aapt2" dump badging WiFiDoctor.apk | head -18
sha256sum WiFiDoctor.apk
