#!/usr/bin/env bash
# The headline behaviour: a case runs Submit -> Risk check -> Approve; each step has a MySQL row,
# a Kafka event and a notification line. Prints the evidence and exits non-zero if anything is missing.
# Env: API_URL, NOTIFY_URL. LOG_DIR (default proof/phase1-local/logs) receives the evidence files.
set -euo pipefail
cd "$(dirname "$0")/.."
API=${API_URL:-http://localhost:18081}
NOTIFY=${NOTIFY_URL:-http://localhost:18082}
PREFIX=${PREFIX:-}
LOG_DIR=${LOG_DIR:-proof/phase1-local/logs}
mkdir -p "$LOG_DIR"
py() { python -c "import sys,json;d=json.load(sys.stdin);$1"; }
post() { curl -fsS -X POST "$API$1" -H 'Content-Type: application/json' -d "$2"; }

{
echo "# POST /cases"
created=$(post /cases '{"applicant":"Alice Example","amount":12000}')
echo "$created" | python -m json.tool
id=$(echo "$created" | py 'print(d["id"])')
for _ in $(seq 40); do
  [ "$(curl -fsS "$API/cases/$id" | py 'print(d["status"])')" = PENDING_APPROVAL ] && break; sleep 1
done
echo "# GET /cases?open=true (first call, then second call)"
curl -fsS -i "$API/cases?open=true" | grep -iE '^x-cache|^\[' | cut -c1-200
curl -fsS -i "$API/cases?open=true" | grep -iE '^x-cache|^\[' | cut -c1-200
echo "# POST /cases/$id/decision"
post "/cases/$id/decision" '{"approved":true}' -o /dev/null -w '%{http_code}\n' || true
for _ in $(seq 40); do
  [ "$(curl -fsS "$API/cases/$id" | py 'print(d["status"])')" = APPROVED ] && break; sleep 1
done
echo "# GET /cases/$id"
curl -fsS "$API/cases/$id" | python -m json.tool
} > >(tee "$LOG_DIR/${PREFIX}api.txt")
wait
sleep 1

steps=$(curl -fsS "$API/cases/$id" | py 'print(",".join(s["step"] for s in d["steps"]))')
[ "$steps" = "Submit,Risk check,Approve" ] || { echo "FAIL steps: $steps"; exit 1; }
echo "$id" > "$LOG_DIR/${PREFIX}headline-case-id.txt"
curl -fsS "$API/cases/$id" | py 'print(d["instanceKey"])' > "$LOG_DIR/${PREFIX}headline-instance-key.txt"
sleep 2
curl -fsS "$NOTIFY/notifications" | python -m json.tool > "$LOG_DIR/${PREFIX}notifications.json"
n=$(grep -c "\\\\\"caseId\\\\\":$id," "$LOG_DIR/${PREFIX}notifications.json" || true)
[ "$n" -ge 3 ] || { echo "FAIL notifications for case $id: $n"; exit 1; }
echo "PASS headline: case $id steps=[$steps] notifications=$n"
