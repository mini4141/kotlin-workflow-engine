#!/usr/bin/env bash
# Capture proof for a phase: scripts/capture-proof.sh phase1-local | phase2-cloud
# phase2-cloud reads CONSOLE_URL, OPERATE_URL, API_URL and NOTIFY_URL (port-forwards) from the environment.
set -euo pipefail
cd "$(dirname "$0")/.."
phase=${1:?usage: capture-proof.sh phase1-local|phase2-cloud}
out=proof/$phase
mkdir -p "$out/screenshots" "$out/logs" "$out/tests"
prefix=""; [ "$phase" = phase2-cloud ] && prefix="cloud-"
export CONSOLE_URL=${CONSOLE_URL:-http://localhost:13000}
export OPERATE_URL=${OPERATE_URL:-http://localhost:18080}
export API_URL=${API_URL:-http://localhost:18081}
export NOTIFY_URL=${NOTIFY_URL:-http://localhost:18082}
(cd tools/proof && npm install --no-audit --no-fund --loglevel=error)

LOG_DIR="$out/logs" PREFIX="$prefix" scripts/headline.sh
KEY=$(cat "$out/logs/${prefix}headline-instance-key.txt")
node tools/proof/capture.mjs console "$out/screenshots" "${prefix}01-console" "$CONSOLE_URL"
node tools/proof/capture.mjs operate "$out/screenshots" "${prefix}02-camunda" "$OPERATE_URL" "$KEY"

if [ "$phase" = phase1-local ]; then
  docker compose exec -T redpanda rpk topic consume case.events -o start -n 1000 -f '%k %v\n' --timeout 5s 2>/dev/null \
    | grep -E "^$(cat "$out/logs/headline-case-id.txt") " > "$out/logs/kafka-consume.txt" || true; wc -l < "$out/logs/kafka-consume.txt"
  docker compose exec -T mysql mysql -ukwe -p"${MYSQL_PASSWORD:-kwe-local-only}" kwe -t \
    -e "SELECT id, applicant, amount, status, risk_score FROM cases; SELECT * FROM case_events ORDER BY id;" > "$out/logs/db.txt" 2>/dev/null
  { echo '$ redis-cli keys / ttl after a list call'; curl -fsS "$API_URL/cases?open=true" >/dev/null
    docker compose exec -T redis redis-cli --raw keys 'cases:*'; docker compose exec -T redis redis-cli ttl cases:open; } > "$out/logs/redis.txt" 2>&1
  docker compose logs notifications --no-log-prefix 2>/dev/null | grep NOTIFY | tail -10 > "$out/logs/notifications-log.txt"
else
  curl -fsS "$API_URL/cases" | python -m json.tool > "$out/logs/cloud-cases.json"
fi
echo "captured $out"
