#!/bin/bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Indica la cartella SDK Android}"
BT=${BT:-$ANDROID_HOME/build-tools/35.0.0}
PLATFORM=${PLATFORM:-$ANDROID_HOME/platforms/android-35/android.jar}
export PATH="$BT:$PATH"
SIGN=${SIGN:-$PWD/signing}
OUT=${OUT:-$PWD/build}
mkdir -p "$OUT" "$SIGN"
B=$(mktemp -d)
trap 'rm -rf -- "$B"' EXIT
mkdir "$B/classes" "$B/dex" "$B/tests"
cp -R app/src/main "$B/src"
sed -i 's|<manifest |<manifest package="it.granze.duetto" |' "$B/src/AndroidManifest.xml"
if [[ "${FIXTURE:-no}" == yes ]]; then
  sed -i 's/com.openai.chatgpt/it.granze.prova/g' "$B/src/AndroidManifest.xml" "$B/src/java/it/granze/duetto/Profiles.java" "$B/src/res/xml/dot_access.xml"
  DEST=Test
else
  DEST=DotDock
fi
javac -encoding UTF-8 -cp "$PLATFORM" -d "$B/tests" "$B/src/java/it/granze/duetto/"{Choice,CallAvatar,WakeWord,ClockLayout,LightCurve,HeatState}.java test/ChoiceTest.java test/ClockVoiceTest.java test/TranslationTest.java test/HeatTest.java
java -cp "$B/tests" it.granze.duetto.ChoiceTest
java -cp "$B/tests" it.granze.duetto.ClockVoiceTest
java -cp "$B/tests" it.granze.duetto.TranslationTest
java -cp "$B/tests" it.granze.duetto.HeatTest
aapt2 compile --dir "$B/src/res" -o "$B/res.zip"
aapt2 link -A "$B/src/assets" -I "$PLATFORM" --manifest "$B/src/AndroidManifest.xml" --java "$B/java" -o "$B/base.apk" "$B/res.zip"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLATFORM" -classpath "$BT/core-lambda-stubs.jar" -d "$B/classes" $(find "$B/src/java" "$B/java" -name '*.java')
jar cf "$B/compiled.jar" -C "$B/classes" .
d8 --release --min-api 29 --lib "$PLATFORM" --output "$B/dex" "$B/compiled.jar"
jar uf0 "$B/base.apk" -C "$B/dex" classes.dex
zipalign -f -p 4 "$B/base.apk" "$B/aligned.apk"
if [[ ! -e "$SIGN/duetto.p12" ]]; then
  head -c 36 /dev/urandom | base64 > "$SIGN/password"
  keytool -genkeypair -noprompt -keystore "$SIGN/duetto.p12" -storetype PKCS12 -storepass:file "$SIGN/password" -keyalg RSA -keysize 3072 -validity 10000 -alias duetto -dname "CN=DotDock local"
fi
apksigner sign --ks "$SIGN/duetto.p12" --ks-pass "file:$SIGN/password" --ks-key-alias duetto --v4-signing-enabled false --out "$OUT/$DEST.apk" "$B/aligned.apk"
zipalign -c 4 "$OUT/$DEST.apk"
apksigner verify --verbose "$OUT/$DEST.apk"
aapt2 dump badging "$OUT/$DEST.apk" | head -15 || true
