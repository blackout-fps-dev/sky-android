#!/bin/bash
set -e
export LD_LIBRARY_PATH="$SDK/build-tools/34.0.0/lib64:${LD_LIBRARY_PATH:-}"
PROJ=$(cd "$(dirname "$0")" && pwd)
SDK=${ANDROID_SDK_ROOT:-/workspace/sdk}
BT=$SDK/build-tools/34.0.0
PLAT=${SKY_PLATFORM:-$SDK/platforms/android-35/android.jar}
OUT=$PROJ/build
KS=$PROJ/signing/sky.jks
KP=${SKY_KS_PASS:-skyBuild2026}
rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex"
"$BT/aapt2" compile --dir "$PROJ/res" -o "$OUT/res/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$PLAT" \
  --manifest "$PROJ/AndroidManifest.xml" --java "$OUT/gen" \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code "${SKY_VC:-1}" --version-name "${SKY_VN:-1.0}" \
  "$OUT/res/res.zip"
"${JAVA_HOME:+$JAVA_HOME/bin/}javac" -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLAT" -classpath "$PLAT" \
  -d "$OUT/classes" $(find "$PROJ/src" "$OUT/gen" -name '*.java')
"$BT/d8" --lib "$PLAT" --min-api 26 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q "$OUT/base.apk" classes.dex)
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KP" --key-pass "pass:$KP" \
  --ks-key-alias sky --out "$OUT/sky.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/sky.apk" | head -5
ls -la "$OUT/sky.apk"
