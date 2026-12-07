# Kotlin workflow engine: approval workflows on Camunda, Kafka and Spring Boot

## The problem

Fintech teams run multi-step processes such as account onboarding or loan approval. Each step must be recorded, announced to other systems and visible to the people running the process. This project builds a small version of that: a case moves through three workflow steps, **Submit**, **Risk check** and **Approve**, and every step leaves a database row, a Kafka event and a trace in Camunda.

## Architecture

```mermaid
flowchart LR
  U[React console] --> C[Case service Kotlin]
  C --> M[(MySQL)]
  C --> R[(Redis)]
  C -->|start process, publish decision| Z[Camunda Zeebe]
  Z --> J[Job workers in the case service]
  J --> RS[Risk stub FastAPI]
  C --> K[[Kafka]]
  K --> N[Notifications Java]
```

The case service starts a `case-approval` process. Three job workers handle the steps; the third waits for a decision message published by `POST /cases/{id}/decision`. Each worker updates MySQL, publishes to the `case.events` topic and clears the Redis cache of open tasks. A Java 21 module consumes the topic and logs a notification.

## Stack and requirements

| Requirement | Where it is used | Proof |
|---|---|---|
| Kotlin and Java with Spring Boot | `case-service` (Kotlin), `notifications` (Java 21) | `proof/phase1-local/tests/` |
| Kafka | `case.events` topic: Redpanda locally, a Redpanda pod on EKS | `proof/phase1-local/logs/kafka-consume.txt` |
| Camunda 8 workflow engine | BPMN model, job workers, Operate | `proof/phase1-local/screenshots/02-camunda.png` |
| MySQL and Redis | JPA, Flyway; open-task cache with a 15 s TTL | `proof/phase1-local/logs/db.txt`, `redis.txt`, `api.txt` |
| Kubernetes and Helm on AWS | EKS, `deploy/helm/kwe`, Terraform in `infra/` | `proof/phase2-cloud/resources.txt`, `kubectl.txt` |
| RDS MySQL, ElastiCache, ECR, S3 | Terraform; finished cases are archived to S3 | `proof/phase2-cloud/tests/smoke.txt` |
| CI/CD | GitHub Actions and `.gitlab-ci.yml` | `.github/workflows/ci.yml` |
| React frontend | Vite, TypeScript console | `proof/phase1-local/screenshots/01-console.png` |
| Testcontainers, JUnit 5, MockK, Playwright | unit, workflow integration, e2e | `proof/phase1-local/tests/` |

## What it looks like

![Console with a completed case](../proof/phase1-local/screenshots/01-console.png)

![Camunda Operate: the process instance for the same case](../proof/phase1-local/screenshots/02-camunda.png)

The same flow on EKS:

![Console on EKS](../proof/phase2-cloud/screenshots/cloud-01-console.png)

![Operate on EKS](../proof/phase2-cloud/screenshots/cloud-02-camunda.png)

## What was hard

- **Camunda 8.8 packaging.** The new single image rejects the old Elasticsearch properties (it reports them as conflicting with the new `secondary-storage` ones), and it will not start without secondary storage while authentication is on. The Testcontainers test therefore starts Elasticsearch next to Zeebe.
- **A lost update.** The submit call and the job workers write the same case row at nearly the same moment. A whole-entity save silently overwrote the status. The headline script exposed it, and targeted `UPDATE` queries fixed it.
- **Memory on small nodes.** Zeebe, Elasticsearch, a Kafka pod and four services need two `t3.medium` nodes. A single node did not fit the requests.
- **Cloud access without a public endpoint.** Nothing is exposed: the proof is captured through `kubectl port-forward`, so there is no load balancer to forget in the destroy.

## Cloud cost

The cloud stack lived from 06:49Z to 07:20Z, about 31 minutes: EKS control plane, two `t3.medium` nodes, one `db.t4g.micro`, one `cache.t4g.micro`, ECR and S3. The estimate is under $0.50. `scripts/verify-destroyed.sh` confirms nothing billable is left (`proof/phase3-destroy/verify-destroyed.txt`).

## Reproduce

```bash
scripts/dev-up.sh && scripts/seed.sh   # local stack
scripts/test-all.sh                    # all test layers
scripts/capture-proof.sh phase1-local  # screenshots and logs
scripts/deploy.sh && scripts/smoke-cloud.sh && scripts/destroy.sh && scripts/verify-destroyed.sh
```

See `README.md` for ports and prerequisites.
