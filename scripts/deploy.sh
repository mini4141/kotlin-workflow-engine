#!/usr/bin/env bash
# Phase 2: create the AWS infrastructure, push the four images, install the Helm chart.
set -euo pipefail
cd "$(dirname "$0")/.."
. scripts/aws-env.sh
aws sts get-caller-identity --query Arn --output text >/dev/null
[ -f .local/cloud-start ] || date -u +%FT%TZ > .local/cloud-start
echo "cloud window started: $(cat .local/cloud-start)"

./gradlew --no-daemon -q :case-service:bootJar :notifications:bootJar

terraform -chdir=infra init -input=false
terraform -chdir=infra apply -auto-approve -input=false
out() { terraform -chdir=infra output -raw "$1"; }

aws eks update-kubeconfig --name "$(out cluster_name)" --kubeconfig "$KUBECONFIG" >/dev/null
REPO=$(out ecr_repository_url)
aws ecr get-login-password | docker login --username AWS --password-stdin "$(out ecr_registry)" >/dev/null
for svc in case-service notifications risk-stub console; do
  docker build -q -t "$REPO:$svc-cloud" "$svc"
  docker push -q "$REPO:$svc-cloud"
done

helm upgrade --install kwe deploy/helm/kwe --wait --timeout 20m \
  --set-string image.registry="$REPO" --set-string image.tag=cloud \
  --set-string db.host="$(out rds_address)" --set-string db.password="$(out db_password)" \
  --set-string redis.host="$(out redis_address)" --set-string backupBucket="$(out bucket)"
kubectl get pods -o wide
echo "deployed"
