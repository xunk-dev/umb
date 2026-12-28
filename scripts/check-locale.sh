#!/usr/bin/env bash
set -u
cd "$(dirname "$0")/.."
bad=$(grep -rnE '\.format\(|String\.format\(' --include=*.kt app/src/main designsystem/src/main | grep -v 'Locale\.ROOT' || true)
if [ -n "$bad" ]; then
  echo "FAIL: formatting without Locale.ROOT changes with the Ghost language:"
  echo "$bad"
  exit 1
fi
echo "OK: all formatting uses Locale.ROOT"
