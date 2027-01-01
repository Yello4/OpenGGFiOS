#!/usr/bin/env bash
# Builds the unsigned OpenGGF.ipa on a macOS runner (Xcode + GraalVM 25.0.2 as JAVA_HOME/GRAALVM_HOME).
#
#   ios/scripts/build_app.sh [stage]
#
# Stages run in order: engine, metadata, image, link, package (default: all).
# Output: $IOS_WORK/OpenGGF.ipa. No ROMs or game data are ever added to the app.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
source "$ROOT/ios/scripts/env.sh"
STAGE="${1:-all}"
VERSION="${OPENGGF_IOS_VERSION:-0.1.0}"
BUILD_NUMBER="${OPENGGF_IOS_BUILD:-1}"
ENGINE="$IOS_WORK/engine"
SDK_JARS="$IOS_WORK/graal-sdk"
APP="$IOS_WORK/Payload/OpenGGF.app"
GRAAL_SDK_VERSION="25.0.2"

want() { [ "$STAGE" = all ] || [ "$STAGE" = "$1" ]; }

runtime_classpath() {
  # As on Android, LWJGL (desktop window/GL/audio), Netty and Bouncy Castle (multiplayer servers)
  # and SQLite stay out of the mobile image.
  tr ':' '\n' < "$ENGINE/cp.txt" | grep -v -E '/(lwjgl[-.]|netty-|bcpkix-|bcprov-|bcutil-|sqlite-jdbc-)[^/]*\.jar$' | paste -sd: -
}

if want engine; then
  echo "::group::Compile the engine (Maven)"
  rm -rf "$ENGINE"
  (cd "$ROOT" && mvn -B -q -Dmse=off -Dmaven.test.skip=true "-Dopenggf.android.buildDirectory=$ENGINE" \
      compile exec:exec@pack-host-catalogs dependency:build-classpath -DincludeScope=runtime \
      "-Dmdep.outputFile=$ENGINE/cp.txt")
  test -f "$ENGINE/classes/i18n/catalogs.json"
  echo "::endgroup::"
fi

if want metadata; then
  echo "::group::iOS host classes and reflection metadata"
  mkdir -p "$SDK_JARS"
  for jar in nativeimage word collections; do
    [ -f "$SDK_JARS/$jar.jar" ] || curl -fsSL -o "$SDK_JARS/$jar.jar" \
      "https://repo1.maven.org/maven2/org/graalvm/sdk/$jar/$GRAAL_SDK_VERSION/$jar-$GRAAL_SDK_VERSION.jar"
  done
  FULL_CP="$ENGINE/classes:$(cat "$ENGINE/cp.txt")"
  SDK_CP="$SDK_JARS/nativeimage.jar:$SDK_JARS/word.jar:$SDK_JARS/collections.jar"
  rm -rf "$IOS_WORK/ios-classes" "$IOS_WORK/tool-classes" "$IOS_WORK/metadata"
  javac -source 25 -target 25 -Xlint:-options --add-exports java.base/sun.nio.ch=ALL-UNNAMED \
    -cp "$FULL_CP:$SDK_CP" -d "$IOS_WORK/ios-classes" \
    "$ROOT"/ios/java/com/openggf/ios/*.java "$ROOT/tools/native-image/NativeJsonMetadata.java"
  # Reflection metadata for rewind snapshots, generated from the engine exactly like the desktop image.
  javac -source 25 -target 25 -Xlint:-options -cp "$FULL_CP" -d "$IOS_WORK/tool-classes" "$ROOT/tools/native-image/NativeRewindMetadata.java"
  (cd "$ENGINE/classes" && jar cf "$IOS_WORK/engine-input.jar" com)
  java -cp "$IOS_WORK/tool-classes:$FULL_CP" com.openggf.tools.NativeRewindMetadata "$IOS_WORK/engine-input.jar" "$IOS_WORK/rewind.json"
  mkdir -p "$IOS_WORK/metadata"
  python3 "$ROOT/ios/scripts/reflect_config.py" "$IOS_WORK/rewind.json" "$IOS_WORK/metadata/reflect-config.json"
  echo "::endgroup::"
fi

if want image; then
  echo "::group::AOT-compile the engine for iOS arm64 (native-image)"
  IMAGE_CP="$IOS_WORK/ios-classes:$ENGINE/classes:$(runtime_classpath)"
  sysctl hw.memsize vm.swapusage || true
  ( while sleep 120; do echo "memory: $(sysctl -n vm.swapusage 2>/dev/null)"; done ) &
  WATCH=$!
  # The free macOS runner has 7 GiB; follow the desktop recipe (tools/native-image/README.md):
  # serial collector, heap larger than the machine, quiet code cache, -Os.
  native_image_ios "$IOS_WORK/ni" openggf \
    -Os \
    -J-Xmx14g -J-XX:-UseParallelGC -J-XX:+UseSerialGC -J-Xmn1200m -J-XX:+UseCompactObjectHeaders -J-XX:SweeperThreshold=100 \
    -J-XX:MetaspaceSize=1g -J-XX:ActiveProcessorCount=3 --parallelism=2 \
    -R:MaxHeapSize=1073741824 \
    --add-exports=java.base/sun.nio.ch=ALL-UNNAMED \
    --features=com.openggf.ios.IosFeature \
    "-H:ConfigurationFileDirectories=$IOS_WORK/metadata" \
    -cp "$IMAGE_CP"
  kill "$WATCH" 2>/dev/null || true
  echo "::endgroup::"
fi

if want link; then
  echo "::group::Link the app"
  rm -rf "$IOS_WORK/Payload"
  mkdir -p "$APP"
  weak_jni_stubs "$IOS_WORK/ni/openggf.a" "$IOS_WORK/jni-stubs.c"
  "$IOS_CLANG" -target "$IOS_TARGET" -isysroot "$IOS_SDK" -O2 -fobjc-arc -fmodules \
    -Wno-deprecated-declarations \
    "$ROOT/ios/native/OpenGGFApp.m" "$ROOT/ios/native/ogf_gl.c" "$ROOT/ios/native/ogf_gl_gen.c" "$IOS_WORK/jni-stubs.c" \
    -Wl,-force_load,"$IOS_WORK/ni/openggf.a" \
    "$IOS_GRAAL_DIR/libjava-release.a" "$IOS_GRAAL_DIR/libjvm-release.a" \
    -framework UIKit -framework Foundation -framework QuartzCore -framework OpenGLES -framework CoreGraphics \
    -framework AVFoundation -framework AudioToolbox -framework UniformTypeIdentifiers \
    -framework CoreFoundation -framework Security -framework SystemConfiguration \
    -lz -lc++ -liconv -lresolv \
    -o "$APP/OpenGGF" 2>&1 | tee "$IOS_WORK/link.log"
  test -x "$APP/OpenGGF"
  file "$APP/OpenGGF"
  echo "::endgroup::"
fi

if want package; then
  echo "::group::Bundle and package OpenGGF.ipa"
  SDK_NAME="iphoneos$(xcrun --sdk iphoneos --show-sdk-version)"
  sed -e "s/__VERSION__/$VERSION/" -e "s/__BUILD__/$BUILD_NUMBER/" -e "s/__SDK__/$SDK_NAME/" \
    "$ROOT/ios/native/Info.plist" > "$APP/Info.plist"
  plutil -lint "$APP/Info.plist"
  printf 'APPL????' > "$APP/PkgInfo"
  ICON="$ROOT/src/main/resources/icon/openggf-256.png"
  for spec in "AppIcon60x60@2x.png:120" "AppIcon60x60@3x.png:180" "AppIcon76x76@2x~ipad.png:152" "AppIcon60x60@2x~ipad.png:120"; do
    sips -z "${spec#*:}" "${spec#*:}" "$ICON" --out "$APP/${spec%%:*}" >/dev/null
  done
  strip -x "$APP/OpenGGF" || true
  # No ROMs or game data may ever be inside the app.
  if find "$APP" -type f \( -iname '*.gen' -o -iname '*.md' -o -iname '*.smd' -o -iname '*.bin' -o -iname '*.chd' -o -iname '*.iso' -o -iname '*.cue' \) | grep -q .; then
    echo "::error::Something that looks like a game image is inside the app bundle"; exit 1
  fi
  plutil -p "$APP/Info.plist"
  du -sh "$APP"
  rm -f "$IOS_WORK/OpenGGF.ipa"
  (cd "$IOS_WORK" && zip -qry OpenGGF.ipa Payload)
  ls -la "$IOS_WORK/OpenGGF.ipa"
  echo "::endgroup::"
fi
