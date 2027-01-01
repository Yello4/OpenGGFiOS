#!/usr/bin/env bash
# Shared settings for the iOS build. Source this file on a macOS runner with Xcode.
set -euo pipefail
export IOS_MIN_VERSION="${IOS_MIN_VERSION:-14.0}"
export IOS_TARGET="arm64-apple-ios${IOS_MIN_VERSION}"
export IOS_SDK="$(xcrun --sdk iphoneos --show-sdk-path)"
export IOS_CLANG="$(xcrun --sdk iphoneos --find clang)"
export IOS_CLANGXX="$(xcrun --sdk iphoneos --find clang++)"
# The JDK 25.0.2 iOS runtime (libjava/libjvm) and CAP cache, version-locked to GraalVM 25.0.2.
# https://github.com/utopia-rise/ios-graal-native-image (release jdk25)
export IOS_GRAAL_BUNDLE_URL="${IOS_GRAAL_BUNDLE_URL:-https://github.com/utopia-rise/ios-graal-native-image/releases/download/jdk25/ios-graal-jdk25.zip}"
export IOS_GRAAL_BUNDLE_SHA256="${IOS_GRAAL_BUNDLE_SHA256:-}"
export IOS_WORK="${IOS_WORK:-${RUNNER_TEMP:-/tmp}/openggf-ios}"
export IOS_GRAAL_DIR="$IOS_WORK/ios-graal"
mkdir -p "$IOS_WORK"

fetch_ios_graal() {
  if [ -f "$IOS_GRAAL_DIR/libjava-release.a" ]; then return; fi
  mkdir -p "$IOS_GRAAL_DIR"
  curl -fsSL -o "$IOS_WORK/ios-graal.zip" "$IOS_GRAAL_BUNDLE_URL"
  if [ -n "$IOS_GRAAL_BUNDLE_SHA256" ]; then
    echo "$IOS_GRAAL_BUNDLE_SHA256  $IOS_WORK/ios-graal.zip" | shasum -a 256 -c -
  fi
  unzip -q -o "$IOS_WORK/ios-graal.zip" -d "$IOS_GRAAL_DIR"
  (cd "$IOS_GRAAL_DIR" && shasum -a 256 -c SHA256SUMS)
  cat "$IOS_GRAAL_DIR/manifest.json"
}

# native_image_ios <tempdir> <name> <native-image args...>
# Writes <tempdir>/<name>.a holding the AOT-compiled Java code for iOS arm64.
native_image_ios() {
  local temp="$1" name="$2"; shift 2
  fetch_ios_graal
  rm -rf "$temp"; mkdir -p "$temp"
  local cflags="-target $IOS_TARGET -isysroot $IOS_SDK"
  SDKROOT="$IOS_SDK" CC="$IOS_CLANG" CXX="$IOS_CLANGXX" CFLAGS="$cflags" CPPFLAGS="$cflags" LDFLAGS="$cflags" \
  "$GRAALVM_HOME/bin/native-image" \
    --no-fallback \
    -H:+UnlockExperimentalVMOptions \
    -H:+ExitAfterRelocatableImageWrite \
    -H:+SharedLibrary \
    "-H:TempDirectory=$temp" \
    "-H:Name=$name" \
    -H:+AddAllCharsets \
    -H:-DeadlockWatchdogExitOnTimeout \
    -H:DeadlockWatchdogInterval=0 \
    -H:+RemoveSaturatedTypeFlows \
    -H:-SpawnIsolates \
    -H:PageSize=16384 \
    -R:-UsePerfData \
    -Djdk.internal.lambda.eagerlyInitialize=false \
    -H:+ReportExceptionStackTraces \
    -Dsvm.targetName=iOS \
    -Dsvm.targetArch=arm64 \
    -H:+UseCAPCache \
    "-H:CAPCacheDir=$IOS_GRAAL_DIR/caps" \
    -H:CompilerBackend=lir \
    '-Dsvm.platform=org.graalvm.nativeimage.Platform$IOS_AARCH64' \
    "$@"
  local object
  object="$(find "$temp" -name "$name.o" -print | head -n 1)"
  if [ -z "$object" ]; then echo "::error::native-image wrote no $name.o"; find "$temp" -maxdepth 3 | head -50; return 1; fi
  ls -la "$object"
  rm -f "$temp/$name.a"
  ar -r "$temp/$name.a" "$object"
}

# weak_jni_stubs <archive> <out.c>: weak definitions for JNI natives that nothing on iOS provides.
weak_jni_stubs() {
  local archive="$1" out="$2"
  xcrun nm -gU "$IOS_GRAAL_DIR/libjava-release.a" "$IOS_GRAAL_DIR/libjvm-release.a" 2>/dev/null | awk 'NF>=3{print $NF}' | sort -u > "$IOS_WORK/runtime-defined.txt"
  xcrun nm -u "$archive" | awk '{print $NF}' | grep -E '^_(Java_|JNI_OnLoad_)' | sort -u > "$IOS_WORK/image-jni.txt" || true
  comm -23 "$IOS_WORK/image-jni.txt" "$IOS_WORK/runtime-defined.txt" > "$IOS_WORK/missing-jni.txt"
  {
    echo '#include <stdint.h>'
    sed 's/^_//' "$IOS_WORK/missing-jni.txt" | while read -r sym; do
      [ -n "$sym" ] && echo "__attribute__((weak)) intptr_t $sym(void) { return 0; }"
    done
  } > "$out"
  echo "JNI natives the image names: $(wc -l < "$IOS_WORK/image-jni.txt"); stubbed (missing on iOS): $(wc -l < "$IOS_WORK/missing-jni.txt")"
  head -50 "$IOS_WORK/missing-jni.txt"
}
