# SPECS.md: Kotlin Workflow Engine

## 1. Summary

Operations staff submit cases and approvers decide them. Case services start a Camunda process, job workers call a risk stub and write results, Kafka carries case events to a notification module, MySQL stores cases and Redis caches task lists. The React console shows tasks and history.

**Demo story:**
1. Start the stack and deploy the BPMN model.
2. Submit a case in the console.
3. Watch the process advance in Camunda: submit, risk, approval.
4. Approve the task; see the Kafka event and the notification log.
5. Repeat on EKS and show the same flow.

## 2. Requirement coverage matrix

Each row is a requirement found in the mapped jobs, in generic words (no company names). `Covered by` points to code or config. `Proof` points to a file in `proof/`.

| Requirement | Covered by | Proof |
|---|---|---|
| Kotlin and Java with Spring Boot | `case-service`, `notifications` | `tests/junit.xml` |
| Kafka messaging | `events/` | `logs/kafka-consume.txt` |
| Camunda workflow engine | `workflows/*.bpmn`, workers | `screenshots/02-camunda.png` |
| MySQL and Redis | JPA, Flyway, cache layer | `logs/db.txt` |
| Kubernetes and Helm on AWS | `deploy/helm`, `infra/` | `phase2-cloud/resources.txt` |
| CI/CD (GitHub Actions and GitLab CI) | `.github/`, `.gitlab-ci.yml` | `phase1-local/tests/` |
| React frontend | `console/` | `screenshots/01-console.png` |
| REST APIs and microservices | `case-service` API | `logs/api.txt` |
| Testcontainers integration tests | `src/test` | `tests/junit.xml` |

Mapped jobs (internal, kept out of the repo): 1, 3, 25, 31. Headline items: Kotlin/Java + Spring Boot, Kafka, Camunda, MySQL/Redis, Kubernetes on AWS, React.

## 3. Architecture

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

## 4. Repository layout

```
case-service/          Kotlin Spring Boot
notifications/         Java module
workflows/             BPMN
risk-stub/             FastAPI stub
console/               React
deploy/helm/  infra/   Terraform
scripts/  docs/  tests/  proof/
```

## 5. Features (end-to-end)

### F1: Case API
- `POST /cases`, `GET /cases`, `POST /cases/{id}/decision`.
- **Accept:** A case is stored in MySQL.

### F2: BPMN process
- Three-step process started by the API; workers call the risk stub.
- **Accept:** The process instance completes in Camunda.

### F3: Events
- Kafka topic `case.events`; the Java module logs notifications.
- **Accept:** Each step has an event and a log line.

### F4: Redis cache
- Cache open-task lists with short TTL.
- **Accept:** A second list call hits the cache.

### F5: Console
- React page: create case, task list, history.
- **Accept:** Screenshot shows a completed case.

## 6. Data model

- `cases(id, applicant, amount, status, created_at)`
- `case_events(id, case_id, step, at)`

## 7. Interfaces

- **HTTP:** `/cases`, `/cases/{id}/decision`, `/healthz`.
- **Kafka:** `case.events`.
- **Zeebe:** process `case-approval`.

## 8. Test plan

| Layer | Test |
|---|---|
| unit | services with MockK |
| integration | Testcontainers: MySQL, Redis, Kafka, Zeebe |
| e2e | Playwright submits and approves a case |
| smoke (cloud) | submit one case on EKS |

## 9. Phase 1: Local

Docker Compose runs MySQL, Redis, Redpanda, Zeebe with Operate, the services and the console.

- [ ] `tests/`: test reports for every layer in §8
- [ ] `logs/`: output of the headline check and each requirement log named in §2
- [ ] `screenshots/01-...png` onward: one per screenshot named in §2, named NN-what-it-shows

## 10. Phase 2: Cloud (AWS)

| Local | AWS |
|---|---|
| MySQL container | RDS MySQL |
| Redis | ElastiCache |
| Redpanda | Kafka pod (or MSK Serverless) |
| Compose services | EKS |
| local registry | ECR |

`scripts/deploy.sh`:
1. `terraform apply` in `infra/`
2. push images, `helm upgrade` Zeebe and the services
3. deploy the BPMN model and seed
4. submit and approve one case on EKS

- [ ] `screenshots/01-cloud-....png` for the headline behaviour on the cloud
- [ ] `logs/` smoke output, `resources.txt`

## 11. Phase 3: Destroy

Run `scripts/destroy.sh` (delete Helm releases and PVCs, scale deployments to 0, empty ECR and S3, then `terraform destroy`). `verify-destroyed.sh` checks for no EKS clusters, load balancers, EBS volumes, RDS, ElastiCache, ECR and S3.

## 12. Out of scope

Real identity checks, complex BPMN branching, tenant isolation, authentication.
