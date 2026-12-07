#!/usr/bin/env bash
# Load demo data: one case that is approved and one left open, so the console never starts empty.
set -euo pipefail
API=${API_URL:-http://localhost:18081}
json() { curl -fsS -X POST "$API$1" -H 'Content-Type: application/json' -d "$2"; }
id1=$(json /cases '{"applicant":"Bob Seed","amount":4200}' | python -c 'import sys,json;print(json.load(sys.stdin)["id"])')
json /cases '{"applicant":"Carol Seed","amount":88000}' >/dev/null
for _ in $(seq 30); do
  s=$(curl -fsS "$API/cases/$id1" | python -c 'import sys,json;print(json.load(sys.stdin)["status"])')
  [ "$s" = PENDING_APPROVAL ] && break; sleep 1
done
json "/cases/$id1/decision" '{"approved":true}' >/dev/null
echo "seeded cases (Bob approved, Carol open)"
