#!/bin/bash
# Puts the original «قبول شو» apps (their compiled Flutter UI + unlocked content) into app/qflutter/ so the
# release build runs them inside معلم ۲۸. Input: the three single APKs (default /workspace/work/orig/single).
# Output (not in git): app/qflutter/assets/qflutter/<id>/{libapp.so,flutter_assets/}, app/qflutter/jniLibs/...
set -e
SRC="${1:-/workspace/work/orig/single}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/app/qflutter"
rm -rf "$OUT"; mkdir -p "$OUT/assets/qflutter" "$OUT/jniLibs/arm64-v8a"
T=$(mktemp -d)
for id in ap1406 dastgahejraei amoozegari; do
  apk="$SRC/$id.apk"; [ -f "$apk" ] || { echo "missing $apk"; exit 1; }
  mkdir -p "$T/$id"; unzip -q "$apk" 'lib/arm64-v8a/*' 'assets/flutter_assets/*' -d "$T/$id"
  d="$OUT/assets/qflutter/$id"; mkdir -p "$d"
  cp "$T/$id/lib/arm64-v8a/libapp.so" "$d/libapp.so"
  cp -r "$T/$id/assets/flutter_assets" "$d/flutter_assets"
done
# Shared native parts (identical in the three apps): the engine (stripped, ~12 MB) and the FFI libraries.
for so in libflutter.so libpdfium.so libdartjni.so; do cp "$T/ap1406/lib/arm64-v8a/$so" "$OUT/jniLibs/arm64-v8a/"; done
rm -rf "$T"
du -sh "$OUT"/assets/qflutter/* "$OUT/jniLibs"
# The original apps run only on 64-bit ARM. Empty placeholders keep معلم ۲۸ installable on every other phone
# (Android installs an APK only if it carries its ABI); there the section uses the built-in screens.
for abi in armeabi-v7a x86 x86_64; do mkdir -p "$OUT/jniLibs/$abi"; printf '' > "$OUT/jniLibs/$abi/libqstub.so"; done
