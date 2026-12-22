#!/usr/bin/env bash
set -euo pipefail

# Prunes intentionally removed legacy files listed in native/scripts/deleted_legacy_files.txt
# when an incremental workspace or sync re-introduces stale paths.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
NATIVE_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
MANIFEST="${NATIVE_ROOT}/scripts/deleted_legacy_files.txt"

if [ ! -f "$MANIFEST" ]; then
  echo "No legacy cleanup manifest found at ${MANIFEST}."
  exit 0
fi

PRUNED=0
while IFS= read -r raw_line || [ -n "$raw_line" ]; do
  f="${raw_line%%#*}"
  f="$(printf '%s' "$f" | xargs)"
  [ -z "$f" ] && continue
  case "$f" in
    /*|*..*|*"*"*|*"?"*|*"["*)
      echo "::error file=native/scripts/deleted_legacy_files.txt::Unsafe path rejected in legacy manifest: ${f}"
      exit 1
      ;;
    app/src/*)
      ;;
    *)
      echo "::error file=native/scripts/deleted_legacy_files.txt::Path must start with app/src/: ${f}"
      exit 1
      ;;
  esac
  TARGET="${NATIVE_ROOT}/${f}"
  if [ -e "$TARGET" ] && [ ! -L "$TARGET" ]; then
    echo "::warning file=native/${f}::Pruned intentionally deleted legacy file from CI workspace (sync drift). Remove permanently with: git rm native/${f}"
    rm -f -- "$TARGET"
    PRUNED=$((PRUNED + 1))
  fi
done < "$MANIFEST"

echo "Legacy sync cleanup pruned ${PRUNED} stale file(s) from CI workspace."
