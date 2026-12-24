#!/bin/bash
# JVM screenshots + smoke test of «معلم ۲۸» (Robolectric native graphics; no emulator needed — the sandbox has no KVM).
# Renders the real MainActivity with the real assets (content.json / notes.json / past.json) on a 411x891dp phone
# (420dpi, Persian/RTL), light and dark, and saves PNGs to /workspace/work/moalem2/reports/screens/<timestamp>/.
#
# Usage: tools/screens.sh            # screenshots (light + dark) + smoke test
#        tools/screens.sh shots      # screenshots only
#        tools/screens.sh smoke      # smoke test only (all tabs + every NavHost route, fails on any crash), normal + small mode
#        tools/screens.sh dpad       # D-pad focus movement test only (small mode, small keypad phone)
#        tools/screens.sh smallphone    # small keypad phone at real 240x320 px, ldpi + mdpi, light + dark, auto mode (dedicated small-phone UI)
#        tools/screens.sh qabul      # «اپ‌های قبول شو» screens (light + dark)
#        tools/screens.sh small      # small-screen mode only: small keypad phone (240x320 px ldpi, light+dark), 320x480 mdpi, small smoke
# Test deps are testImplementation only: the release APK (tools/build_apk.sh) is unaffected.
# Uses the RELEASE unit-test variant so it reuses the classes compiled by assembleRelease (no separate debug compile).
set -e
export JAVA_HOME=/tmp/tc/jdk ANDROID_HOME=/tmp/tc/sdk GRADLE_USER_HOME=/tmp/tc/gh PATH=/tmp/tc/jdk/bin:$PATH
cd "$(dirname "$(readlink -f "$0")")/.."
[ -x /tmp/tc/gradle-8.9/bin/gradle ] || { echo "toolchain missing: run tools/setup_toolchain.sh" >&2; exit 1; }
# Never run two Gradle builds at once (2 cores / 7 GB): wait for any other build to finish.
while pgrep -f '^[^ ]*java .*(GradleMain|GradleDaemon|GradleWorkerMain)' >/dev/null; do echo "waiting for another Gradle build to finish..."; sleep 20; done

ts=$(TZ=Asia/Tehran date +%Y%m%d-%H%M%S)   # Tehran time
out=/workspace/work/moalem2/reports/screens/$ts
mkdir -p "$out"
case "${1:-all}" in
  shots) filt=(--tests 'ir.moalem28.app.ScreensLightTest' --tests 'ir.moalem28.app.ScreensDarkTest') ;;
  smoke) filt=(--tests 'ir.moalem28.app.SmokeTest' --tests 'ir.moalem28.app.SmokeSmallTest' --tests 'ir.moalem28.app.DpadSmallTest') ;;
  dpad)  filt=(--tests 'ir.moalem28.app.DpadSmallTest') ;;
  qabul) filt=(--tests 'ir.moalem28.app.QabulshoLightTest' --tests 'ir.moalem28.app.QabulshoDarkTest') ;;
  small1) filt=(--tests 'ir.moalem28.app.ScreensSmallPhoneTest') ;;
  smallphone) filt=(--tests 'ir.moalem28.app.SmallPhoneLdpiLightTest' --tests 'ir.moalem28.app.SmallPhoneLdpiDarkTest' --tests 'ir.moalem28.app.SmallPhoneMdpiLightTest' --tests 'ir.moalem28.app.SmallPhoneMdpiDarkTest') ;;
  small) filt=(--tests 'ir.moalem28.app.ScreensSmallPhoneTest' --tests 'ir.moalem28.app.ScreensSmallPhoneDarkTest' --tests 'ir.moalem28.app.ScreensSmallMdpiTest' --tests 'ir.moalem28.app.SmokeSmallTest' --tests 'ir.moalem28.app.DpadSmallTest') ;;
  *)     filt=() ;;
esac
echo "sdk.dir=/tmp/tc/sdk" > local.properties
trap 'rm -f local.properties' EXIT
set +e
/tmp/tc/gradle-8.9/bin/gradle --no-daemon testReleaseUnitTest "${filt[@]}" \
  -Pkotlin.compiler.execution.strategy=in-process -Pandroid.aapt2FromMavenOverride=/tmp/tc/armtools/build-tools/aapt2 \
  -PscreensDir="$out" -Dorg.gradle.jvmargs="-Xmx1536m -Dfile.encoding=UTF-8" 2>&1 | tee "$out/gradle.log" \
  | grep --line-buffered -E '(SCREEN|WARN|DPAD|TAB ok|ROUTE ok|PASSED|FAILED|SKIPPED|BUILD|Exception:|Error:|^e: )'
rc=${PIPESTATUS[0]}
set -e
cp -r app/build/reports/tests/testReleaseUnitTest "$out/test-report" 2>/dev/null || true
echo
echo "PNGs ($(ls "$out"/*.png 2>/dev/null | wc -l)) in: $out"
ls -1 "$out"/*.png 2>/dev/null
echo "HTML test report: $out/test-report/index.html   full log: $out/gradle.log"
exit $rc
