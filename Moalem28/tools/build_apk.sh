#!/bin/bash
# Build the user APK (RELEASE: R8 + resource shrinking + baseline profiles, signed with the release key from keystore.properties or env vars)
# on the aarch64 sandbox. Debug builds of Compose are several times slower on the phone: do not ship them.
# Toolchain in /tmp/tc (recreate with tools/setup_toolchain.sh if missing).
set -e
export JAVA_HOME=/tmp/tc/jdk ANDROID_HOME=/tmp/tc/sdk GRADLE_USER_HOME=/tmp/tc/gh PATH=/tmp/tc/jdk/bin:$PATH
cd "$(dirname "$(readlink -f "$0")")/.."   # project root (= /workspace/work/moalem/Moalem28)
# past_img is referenced by ~210 past-exam questions; it must ship in the APK (was empty in the source tree once).
n_img=$(ls app/src/main/assets/past_img 2>/dev/null | wc -l)
if [ "$n_img" -lt 200 ]; then echo "ERROR: app/src/main/assets/past_img has only $n_img files (expected ~215). Restore it before building." >&2; exit 1; fi
echo "sdk.dir=/tmp/tc/sdk" > local.properties
trap 'rm -f local.properties' EXIT
/tmp/tc/gradle-8.9/bin/gradle --no-daemon -q assembleRelease -Pkotlin.compiler.execution.strategy=in-process -Pandroid.aapt2FromMavenOverride=/tmp/tc/armtools/build-tools/aapt2 "$@"
ls -la app/build/outputs/apk/release/
apk=app/build/outputs/apk/release/app-release.apk
# The release APK is signed (signingConfig "app"); check it so a broken signature is never shipped.
/tmp/tc/sdk/build-tools/34.0.0/apksigner verify "$apk" && echo "signature OK"
echo "baseline profile in APK: $(unzip -l "$apk" | grep -c 'assets/dexopt/baseline.prof')"
echo "past_img in APK: $(unzip -l "$apk" | grep -c 'assets/past_img/')"
