#!/usr/bin/env bash
set -euo pipefail

PACKAGE="${PACKAGE:-app.morphe.android.youtube.dev}"
TAG="${TAG:-YT_EXPAND}"
URL="${URL:-}"
DURATION="${DURATION:-10}"
LOG_FILE="${LOG_FILE:-/tmp/morphe-adb-watch.log}"
SCREENSHOT_PATH="${SCREENSHOT_PATH:-}"
ADB_SERIAL="${ADB_SERIAL:-}"

usage() {
  cat <<'EOF'
Usage: scripts/adb-debug-watch.sh [options]

Streams filtered adb logcat live (safe for HyperOS 128 KiB ring buffers), optionally
opens a deep link URL via Android VIEW intent (bypassing blocked input tap), and
optionally captures a wakefulness-checked screenshot.

Options:
  -u, --url <url>          YouTube URL to open via am start VIEW intent
  -p, --package <pkg>      Target package (default: app.morphe.android.youtube.dev)
  -t, --tag <tag>          Logcat filter tag (default: YT_EXPAND)
  -d, --duration <sec>     Seconds to stream logs after launch (default: 10)
  -l, --log-file <path>    Output log file (default: /tmp/morphe-adb-watch.log)
  -s, --screenshot <path>  Optional PNG screenshot output path
      --serial <serial>    Optional adb device serial
  -h, --help               Show this help
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -u|--url) URL="$2"; shift 2 ;;
    -p|--package) PACKAGE="$2"; shift 2 ;;
    -t|--tag) TAG="$2"; shift 2 ;;
    -d|--duration) DURATION="$2"; shift 2 ;;
    -l|--log-file) LOG_FILE="$2"; shift 2 ;;
    -s|--screenshot) SCREENSHOT_PATH="$2"; shift 2 ;;
    --serial) ADB_SERIAL="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Unknown option: $1" >&2; usage >&2; exit 1 ;;
  esac
done

ADB_CMD=(adb)
if [[ -n "$ADB_SERIAL" ]]; then
  ADB_CMD+=(-s "$ADB_SERIAL")
fi

"${ADB_CMD[@]}" get-state >/dev/null
WAKE="$("${ADB_CMD[@]}" shell dumpsys power | grep -m1 'mWakefulness=' | tr -d '\r' || true)"
echo "==> Device state: ${WAKE:-unknown}"

LOGCAT_PID=""
cleanup() {
  if [[ -n "$LOGCAT_PID" ]] && kill -0 "$LOGCAT_PID" 2>/dev/null; then
    kill "$LOGCAT_PID" 2>/dev/null || true
    wait "$LOGCAT_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT

"${ADB_CMD[@]}" logcat -c
"${ADB_CMD[@]}" logcat -v time -s "$TAG:V" AndroidRuntime:E > "$LOG_FILE" 2>&1 &
LOGCAT_PID="$!"

if [[ -n "$URL" ]]; then
  echo "==> Launching URL in $PACKAGE: $URL"
  "${ADB_CMD[@]}" shell am start -a android.intent.action.VIEW -d "$URL" "$PACKAGE"
else
  echo "==> Bringing $PACKAGE to foreground..."
  "${ADB_CMD[@]}" shell monkey -p "$PACKAGE" -c android.intent.category.LAUNCHER 1 >/dev/null
fi

echo "==> Streaming logcat ($TAG:V + AndroidRuntime:E) for ${DURATION}s -> $LOG_FILE"
sleep "$DURATION"

cleanup
LOGCAT_PID=""

echo "==> Captured log output:"
cat "$LOG_FILE"

if [[ -n "$SCREENSHOT_PATH" ]]; then
  WAKE_NOW="$("${ADB_CMD[@]}" shell dumpsys power | grep -m1 'mWakefulness=' | tr -d '\r' || true)"
  if [[ "$WAKE_NOW" != *"Awake"* ]]; then
    echo "Warning: Device does not appear Awake ($WAKE_NOW); screenshot may be blank." >&2
  fi
  "${ADB_CMD[@]}" exec-out screencap -p > "$SCREENSHOT_PATH"
  echo "==> Saved screenshot: $SCREENSHOT_PATH"
fi
