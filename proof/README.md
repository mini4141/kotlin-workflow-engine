# Proof index

Each artifact on one line, with what it proves. Account ids, IPs and keys are redacted.

## Phase 1: local (Docker Compose)

| Artifact | Proves |
|---|---|
| `phase1-local/screenshots/01-console.png` | React console: a case submitted, approved, with its three steps listed (React frontend, REST API) |
| `phase1-local/screenshots/02-camunda.png` | Camunda Operate: the `case-approval` process instance for the same case, completed (Camunda workflow engine) |
| `phase1-local/logs/api.txt` | REST calls: create case, open list MISS then HIT, decision, final case with three steps (REST APIs, Redis cache) |
| `phase1-local/logs/kafka-consume.txt` | The three `case.events` records for the headline case (Kafka messaging) |
| `phase1-local/logs/notifications.json`, `notifications-log.txt` | The Java module consumed each event and logged a notification (Kotlin and Java) |
| `phase1-local/logs/db.txt` | MySQL rows in `cases` and `case_events` (MySQL, Flyway, JPA) |
| `phase1-local/logs/redis.txt` | The `cases:open` key and its TTL in Redis (Redis cache) |
| `phase1-local/logs/headline-case-id.txt`, `headline-instance-key.txt` | Ids that link the console case to its Camunda process instance |
| `phase1-local/tests/*.xml`, `*.log` | JUnit and MockK unit tests, Testcontainers workflow test (MySQL, Redis, Kafka, Zeebe), risk stub tests, console build, headline check, Playwright e2e |

## Phase 2: cloud (AWS, EKS)

| Artifact | Proves |
|---|---|
| `phase2-cloud/screenshots/cloud-01-console.png` | The same flow in the console served from EKS |
| `phase2-cloud/screenshots/cloud-02-camunda.png` | The process instance in Operate running on EKS |
| `phase2-cloud/logs/cloud-api.txt` | REST calls against the case service on EKS (RDS MySQL, ElastiCache) |
| `phase2-cloud/logs/cloud-notifications.json`, `cloud-notifications-log.txt` | Kafka pod to the Java notifications module on EKS |
| `phase2-cloud/logs/kubectl.txt` | Nodes and pods at capture time |
| `phase2-cloud/tests/smoke.txt` | Smoke test: one case submitted and approved on EKS, archived in S3 |
| `phase2-cloud/resources.txt` | Cloud resources deployed (Terraform state list and tagged resources) |

## Phase 3: destroy

| Artifact | Proves |
|---|---|
| `phase3-destroy/destroy.txt` | Output of `scripts/destroy.sh` |
| `phase3-destroy/verify-destroyed.txt` | Nothing billable tagged `Project=kotlin-workflow-engine` remains |
