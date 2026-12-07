#!/usr/bin/env bash
# Phase 2 smoke test and proof capture against EKS (through kubectl port-forward): submit and approve one case.
set -euo pipefail
cd "$(dirname "$0")/.."
. scripts/aws-env.sh
out=proof/phase2-cloud
mkdir -p "$out/logs" "$out/tests" "$out/screenshots"
redact() { sed -E 's/[0-9]{12}/<account>/g; s/([0-9]{1,3}\.){3}[0-9]{1,3}/<ip>/g'; }
tf() { terraform -chdir=infra output -raw "$1"; }

kubectl port-forward svc/case-service 28081:8080 >/dev/null 2>&1 &
kubectl port-forward svc/notifications 28082:8080 >/dev/null 2>&1 &
kubectl port-forward svc/console 23000:80 >/dev/null 2>&1 &
kubectl port-forward svc/camunda 28080:8080 >/dev/null 2>&1 &
trap 'kill $(jobs -p) 2>/dev/null || true' EXIT
for _ in $(seq 1 60); do curl -fsS localhost:28081/healthz >/dev/null 2>&1 && curl -fsS localhost:28082/healthz >/dev/null 2>&1 && break; sleep 2; done

export API_URL=http://localhost:28081 NOTIFY_URL=http://localhost:28082 CONSOLE_URL=http://localhost:23000 OPERATE_URL=http://localhost:28080
{
  echo "== submit and approve one case on EKS"
  LOG_DIR="$out/logs" PREFIX=cloud- scripts/headline.sh
  CASE=$(cat "$out/logs/cloud-headline-case-id.txt")
  echo "== archived case in S3"
  aws s3 ls "s3://$(tf bucket)/cases/" | redact
  aws s3 cp "s3://$(tf bucket)/cases/$CASE.json" - | python -m json.tool | redact | head -12
  echo "PASS: case $CASE completed on EKS and archived in S3"
} 2>&1 | tee "$out/tests/smoke.txt"

kubectl get nodes,pods -o wide 2>&1 | redact > "$out/logs/kubectl.txt"
kubectl logs deploy/notifications --tail=15 2>&1 | grep NOTIFY | redact > "$out/logs/cloud-notifications-log.txt" || true
{
  echo "# Cloud resources (account id and IPs redacted)"
  terraform -chdir=infra state list
  echo; echo "# Tagged Project=kotlin-workflow-engine"
  aws resourcegroupstaggingapi get-resources --tag-filters Key=Project,Values=kotlin-workflow-engine --query 'ResourceTagMappingList[].ResourceARN' --output text | tr '\t' '\n' | sort
  echo; echo "# Started: $(cat .local/cloud-start)"
} 2>&1 | redact > "$out/resources.txt"

scripts/capture-proof.sh phase2-cloud
