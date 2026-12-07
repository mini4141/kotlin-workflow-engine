#!/usr/bin/env bash
# Start the whole stack locally. The Kotlin and Java jars are built on the host first.
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew --no-daemon -q :case-service:bootJar :notifications:bootJar
docker compose up -d --build --wait --wait-timeout 420
echo "Console http://localhost:13000  Operate http://localhost:18080/operate (demo/demo)  API http://localhost:18081"
