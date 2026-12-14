#!/usr/bin/env bash
set -uo pipefail
cd "$(dirname "$0")/web-tests"
ATTEMPTS="${WEB_TEST_ATTEMPTS:-2}"
FAILED=()
for test in *.js; do
  case "$test" in harness.js|ghost-probes.js|replay-fixture.js|replay-reqkit.js) continue;; esac
  ok=0
  for attempt in $(seq 1 "$ATTEMPTS"); do
    echo "::group::$test (attempt $attempt)"
    if node "$test"; then ok=1; fi
    echo "::endgroup::"
    [ "$ok" -eq 1 ] && break
  done
  [ "$ok" -eq 1 ] || FAILED+=("$test")
done
if [ "${#FAILED[@]}" -ne 0 ]; then
  echo "FAILED WEB TESTS (${#FAILED[@]}):"
  printf ' - %s\n' "${FAILED[@]}"
  exit 1
fi
echo "OK: all web tests passed"
