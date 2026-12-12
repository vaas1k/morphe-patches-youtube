#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

if [[ -z "${JAVA_HOME:-}" && -d "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ]]; then
  export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
fi
if [[ -z "${ANDROID_HOME:-}" && -d "$HOME/Library/Android/sdk" ]]; then
  export ANDROID_HOME="$HOME/Library/Android/sdk"
fi

MORPHE_JAR="${MORPHE_JAR:-}"
OFFICIAL_PATCHES_MPP="${OFFICIAL_PATCHES_MPP:-}"
STOCK_APK="${STOCK_APK:-}"
OUT_APK="${OUT_APK:-yt-patched-dev.apk}"
RESULT_JSON="${RESULT_JSON:-patch-result.json}"
DEV_PACKAGE_NAME="${DEV_PACKAGE_NAME:-app.morphe.android.youtube.dev}"
DEV_CUSTOM_NAME="${DEV_CUSTOM_NAME:-YouTube Dev}"
SKIP_BUILD=0
BUILD_ONLY=0
INSTALL_APK=0

usage() {
  cat <<'EOF'
Usage: scripts/build-and-patch-dev.sh [options]

Builds the add-on .mpp bundle via Gradle and (unless --build-only is set) patches
a stock YouTube APK side-by-side as YouTube Dev (app.morphe.android.youtube.dev).

Options:
  -m, --morphe-jar <path>        Path to morphe-desktop-*-all.jar (or MORPHE_JAR)
  -o, --official-patches <path>  Path to official patches-*.mpp (or OFFICIAL_PATCHES_MPP)
  -a, --stock-apk <path>         Path to stock YouTube APK (or STOCK_APK)
      --out-apk <path>           Output APK path (default: yt-patched-dev.apk)
  -r, --result-json <path>       Validation result JSON path (default: patch-result.json)
  -p, --package-name <pkg>       Cloned dev package name (default: app.morphe.android.youtube.dev)
  -n, --custom-name <name>       Cloned app label (default: YouTube Dev)
      --skip-build               Skip ./gradlew :patches:buildAndroid
      --build-only               Only build the add-on .mpp bundle and exit
      --install                  Run adb install -r on the patched APK after validation
  -h, --help                     Show this help
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -m|--morphe-jar) MORPHE_JAR="$2"; shift 2 ;;
    -o|--official-patches) OFFICIAL_PATCHES_MPP="$2"; shift 2 ;;
    -a|--stock-apk) STOCK_APK="$2"; shift 2 ;;
    --out-apk) OUT_APK="$2"; shift 2 ;;
    -r|--result-json) RESULT_JSON="$2"; shift 2 ;;
    -p|--package-name) DEV_PACKAGE_NAME="$2"; shift 2 ;;
    -n|--custom-name) DEV_CUSTOM_NAME="$2"; shift 2 ;;
    --skip-build) SKIP_BUILD=1; shift ;;
    --build-only) BUILD_ONLY=1; shift ;;
    --install) INSTALL_APK=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Unknown option: $1" >&2; usage >&2; exit 1 ;;
  esac
done

cd "$REPO_ROOT"

if [[ "$SKIP_BUILD" -eq 0 ]]; then
  echo "==> Building add-on bundle (:patches:buildAndroid)..."
  ./gradlew :patches:buildAndroid --no-daemon
fi

ADDON_MPP="$(find "$REPO_ROOT/patches/build/libs" -maxdepth 1 -type f -name 'patches-*.mpp' ! -name '*-sources.mpp' ! -name '*-javadoc.mpp' | sort | tail -n 1)"
if [[ -z "$ADDON_MPP" || ! -f "$ADDON_MPP" ]]; then
  echo "Error: Could not find built add-on .mpp in $REPO_ROOT/patches/build/libs" >&2
  exit 1
fi
echo "==> Built add-on bundle: $ADDON_MPP"

if [[ "$BUILD_ONLY" -eq 1 ]]; then
  exit 0
fi

for req_var in MORPHE_JAR OFFICIAL_PATCHES_MPP STOCK_APK; do
  if [[ -z "${!req_var}" || ! -f "${!req_var}" ]]; then
    echo "Error: $req_var must point to an existing file (got '${!req_var}')." >&2
    echo "Pass --morphe-jar, --official-patches, and --stock-apk (or set env vars)." >&2
    exit 1
  fi
done

echo "==> Patching side-by-side dev APK ($DEV_PACKAGE_NAME / $DEV_CUSTOM_NAME)..."
# Important: -e <patch> MUST precede its -O <option> flags.
java -jar "$MORPHE_JAR" patch \
  -p="$OFFICIAL_PATCHES_MPP" \
  -e 'Clone app' -O "packageName=$DEV_PACKAGE_NAME" \
  -e 'Custom branding' -O "customName=$DEV_CUSTOM_NAME" \
  -p="$ADDON_MPP" \
  --striplibs=arm64-v8a \
  --validate \
  -r "$RESULT_JSON" \
  -o "$OUT_APK" \
  "$STOCK_APK"

if [[ -f "$RESULT_JSON" ]]; then
  python3 - "$RESULT_JSON" <<'PY'
import json, sys
with open(sys.argv[1], "r", encoding="utf-8") as f:
    data = json.load(f)
if isinstance(data, dict) and data.get("success") is False:
    print("Patch validation reported failure:", data, file=sys.stderr)
    sys.exit(1)
print("==> Validation result:", json.dumps(data, ensure_ascii=False)[:400])
PY
fi

echo "==> Patched APK ready: $OUT_APK"

if [[ "$INSTALL_APK" -eq 1 ]]; then
  echo "==> Installing $OUT_APK via adb install -r..."
  adb install -r "$OUT_APK"
fi
