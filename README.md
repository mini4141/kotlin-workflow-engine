# Kotlin workflow engine

[![ci](https://github.com/mini4141/kotlin-workflow-engine/actions/workflows/ci.yml/badge.svg)](https://github.com/mini4141/kotlin-workflow-engine/actions/workflows/ci.yml)

Kotlin and Java Spring Boot services that run an approval workflow on Camunda 8 (Zeebe). A case moves through three BPMN steps, **Submit**, **Risk check** and **Approve**. Each step writes a MySQL row, emits a Kafka event and shows up in Camunda Operate. A React console lists the open tasks and the history.

- Case service (Kotlin, Spring Boot, JPA, Flyway, Spring Kafka, Redis cache, Camunda job workers)
- Notifications (Java 21 module, Kafka consumer)
- Risk stub (Python FastAPI, canned scores)
- Console (React 18, TypeScript, Vite)
- Tests: JUnit 5, MockK, Testcontainers (MySQL, Redis, Kafka, Zeebe), Playwright
- Delivery: Docker, Helm, Terraform on AWS (EKS, RDS MySQL, ElastiCache, ECR, S3), GitHub Actions and GitLab CI

Proof lives in [`proof/README.md`](proof/README.md). The write-up is [`docs/PORTFOLIO.md`](docs/PORTFOLIO.md).

## Architecture

```mermaid
flowchart LR
  U[React console] --> C[Case service Kotlin]
  C --> M[(MySQL)]
  C --> R[(Redis)]
  C -->|start| Z[Camunda Zeebe]
  Z --> J[Job workers]
  J --> RS[Risk stub FastAPI]
  C --> K[[Kafka]]
  K --> N[Notifications Java]
```

## Quickstart (Docker Desktop, JDK 21, Node 20)

```bash
scripts/dev-up.sh        # builds the jars, starts 9 containers, waits until healthy
scripts/seed.sh          # demo cases
scripts/test-all.sh      # every local test layer, reports in proof/phase1-local/tests/
scripts/dev-down.sh --purge
```

| What | Where |
|---|---|
| Console | http://localhost:13000 |
| Camunda Operate | http://localhost:18080/operate (demo / demo) |
| Case API | http://localhost:18081/cases |
| Notifications | http://localhost:18082/notifications |

## Deploy and destroy (AWS, `ap-southeast-2`)

```bash
scripts/deploy.sh          # terraform apply, push images to ECR, helm install on EKS
scripts/smoke-cloud.sh     # submit and approve one case on EKS, capture proof
scripts/destroy.sh         # helm uninstall, empty S3 and ECR, terraform destroy
scripts/verify-destroyed.sh
```

Needs the AWS profile `kotlin-workflow-engine-deployer`. Nothing is public: the UIs are reached with `kubectl port-forward`. Cost for a 40 minute showcase is a few dollars at most.
