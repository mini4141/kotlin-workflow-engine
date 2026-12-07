#!/usr/bin/env bash
# Run every local test layer. Reports go to proof/phase1-local/tests/ (or $OUT).
# Layers: unit (JUnit+MockK), Java, risk stub, console build, Testcontainers integration (Docker),
# headline check and Playwright e2e (need the compose stack: scripts/dev-up.sh).
set -uo pipefail
cd "$(dirname "$0")/.."
OUT=${OUT:-proof/phase1-local/tests}
mkdir -p "$OUT"
fail=0
run() { name=$1; shift; echo "== $name"; if "$@" >"$OUT/$name.log" 2>&1; then echo "PASS $name"; else echo "FAIL $name"; tail -20 "$OUT/$name.log"; fail=1; fi; }
copy_xml() { for d in case-service notifications; do for k in test integrationTest; do
  [ -d "$d/build/test-results/$k" ] && for f in "$d"/build/test-results/$k/*.xml; do cp "$f" "$OUT/$d-$k-$(basename "$f")"; done; done; done; }

run unit-kotlin-java ./gradlew --no-daemon :case-service:test :notifications:test
run integration-testcontainers ./gradlew --no-daemon :case-service:integrationTest
copy_xml
run risk-stub bash -c 'cd risk-stub && MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W):/work" -w /work python:3.12-slim sh -c "pip install -q --no-cache-dir -r requirements.txt pytest httpx >/dev/null 2>&1 && python -m pytest -q -p no:cacheprovider"'
run console-build bash -c 'cd console && npm ci --no-audit --no-fund --loglevel=error && npm run build'
run headline scripts/headline.sh
run e2e-playwright bash -c "cd tests/e2e && npm ci --no-audit --no-fund --loglevel=error && E2E_JUNIT=../../$OUT/e2e-junit.xml npx playwright test"
exit $fail
