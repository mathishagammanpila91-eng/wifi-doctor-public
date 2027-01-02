#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-/tmp/wifi-sdk}"
BT="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/android-16}"
JDK="${JAVA_HOME:-/tmp/wifi-jdk}"; export JAVA_HOME="$JDK" PATH="$JDK/bin:$PATH"
API="$SDK/platforms/android-36/android.jar"
# Release builds must be signed with existing owner-controlled material. Never regenerate it.
if [ "${RELEASE_SIGNING:-0}" = "1" ]; then
  KEY="${SIGNING_KEYSTORE:?Set SIGNING_KEYSTORE to the recovered release key}"
  PASSFILE="${SIGNING_PASSWORD_FILE:?Set SIGNING_PASSWORD_FILE to a private password file}"
  ALIAS="${SIGNING_KEY_ALIAS:-wifi-doctor-release}"
  test -s "$KEY" || { echo "Release signing key missing; refusing to make a replacement key" >&2; exit 1; }
  test -s "$PASSFILE" || { echo "Release signing password missing" >&2; exit 1; }
fi
mkdir -p out/{gen,classes,dex,test}
rm -rf out/classes out/gen out/test
mkdir -p out/{classes,gen,test}
rm -f out/{unsigned,aligned}.apk out/dex/*.dex
"$JDK/bin/javac" --release 17 -d out/test src/com/vector/wifidoctor/{Core,AdvancedCore,LanPathCore,FaultCore,MultiDeviceCore,RouterTelemetryParser,UpgradeAdvisorCore,Throughput}.java tests/{CoreTest,AdvancedTest,LanPathTest,FaultTest,MultiDeviceTest,RouterTelemetryTest,UpgradeAdvisorTest,ThroughputTest}.java
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.CoreTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.AdvancedTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.LanPathTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.FaultTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.MultiDeviceTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.RouterTelemetryTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.UpgradeAdvisorTest
"$JDK/bin/java" -cp out/test com.vector.wifidoctor.ThroughputTest
python3 -B tests/test_lan_server.py
python3 -B tests/test_theme.py
python3 -B tests/test_signing.py
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -I "$API" --manifest AndroidManifest.xml -A LICENSES --java out/gen -o out/unsigned.apk out/res.zip
"$JDK/bin/javac" --release 17 -cp "$API" -d out/classes $(find src out/gen -name '*.java')
"$JDK/bin/javac" --release 17 -cp "$API:out/classes" -d out/test tests/{SpeedScaleTest,RouterConfigTest}.java
"$JDK/bin/java" -cp "out/test:$API:out/classes" com.vector.wifidoctor.SpeedScaleTest
"$JDK/bin/java" -cp "out/test:$API:out/classes" com.vector.wifidoctor.RouterConfigTest
"$BT/d8" --min-api 30 --lib "$API" --output out/dex $(find out/classes -name '*.class')
(cd out/dex && zip -q -0 ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk
if [ "${RELEASE_SIGNING:-0}" = "1" ]; then
  "$BT/apksigner" sign --ks "$KEY" --ks-pass "file:$PASSFILE" --ks-key-alias "$ALIAS" --out WiFiDoctor.apk out/aligned.apk
else
  # Deliberately ephemeral CI/test key; this branch cannot sign production updates.
  KEY="${SIGNING_KEYSTORE:-.signing/test-signing.p12}"
  mkdir -p "$(dirname "$KEY")"
  if [ ! -f "$KEY" ]; then "$JDK/bin/keytool" -genkeypair -storetype PKCS12 -keystore "$KEY" -storepass android -keypass android -alias testkey -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Wi-Fi Doctor Test Build,O=Personal Android App"; fi
  "$BT/apksigner" sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --ks-key-alias testkey --out WiFiDoctor.apk out/aligned.apk
fi
"$BT/apksigner" verify --verbose --print-certs WiFiDoctor.apk
"$BT/zipalign" -c 4 WiFiDoctor.apk
"$BT/aapt2" dump badging WiFiDoctor.apk | head -18
sha256sum WiFiDoctor.apk
