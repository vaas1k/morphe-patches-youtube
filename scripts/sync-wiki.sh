#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
WIKI_SRC="$REPO_ROOT/docs/wiki"

if [[ ! -d "$WIKI_SRC" ]]; then
  echo "Error: Wiki source directory not found: $WIKI_SRC" >&2
  exit 1
fi

ORIGIN_URL="$(git -C "$REPO_ROOT" remote get-url origin)"
BASE_URL="${ORIGIN_URL%.git}"
WIKI_REMOTE="${WIKI_REMOTE:-${BASE_URL}.wiki.git}"

if ! git ls-remote "$WIKI_REMOTE" >/dev/null 2>&1; then
  echo "GitHub Wiki repository is not initialized yet: $WIKI_REMOTE" >&2
  echo "Create the first Wiki page once in your browser at:" >&2
  echo "  ${BASE_URL}/wiki/_new" >&2
  echo "After saving that initial page, re-run ./scripts/sync-wiki.sh or trigger the 'Sync Wiki' GitHub Action." >&2
  exit 2
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

git clone "$WIKI_REMOTE" "$TMP_DIR/wiki"
cp "$WIKI_SRC"/*.md "$TMP_DIR/wiki/"

cd "$TMP_DIR/wiki"
if [[ -z "$(git status --porcelain)" ]]; then
  echo "==> Wiki is already up to date."
  exit 0
fi

git add -A
git commit -m "docs: sync wiki pages from docs/wiki"
git push origin HEAD
echo "==> Wiki synced successfully to $WIKI_REMOTE"
