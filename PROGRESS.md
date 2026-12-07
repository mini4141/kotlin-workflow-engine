# Progress

Baseline (operation 4, before any work): free disk 54,110 MB on C:; Docker had 3 containers (roblox-trend-analytics-postgres-1, casebook-embeddings, casebook-vector-db), 3 images (2.84 GB), 10 volumes, networks bridge/host/none/kind/casebook_default/roblox-trend-analytics_default, no kind clusters, empty build cache.

## Coverage matrix (SPECS §2)

- [x] Kotlin and Java with Spring Boot: `case-service`, `notifications`: `tests/junit.xml`
- [x] Kafka messaging: `events/`: `logs/kafka-consume.txt`
- [x] Camunda workflow engine: `workflows/*.bpmn`, workers: `screenshots/02-camunda.png`
- [x] MySQL and Redis: JPA, Flyway, cache layer: `logs/db.txt`
- [x] Kubernetes and Helm on AWS: `deploy/helm`, `infra/`: `phase2-cloud/resources.txt`
- [x] CI/CD (GitHub Actions and GitLab CI): `.github/`, `.gitlab-ci.yml`: `phase1-local/tests/`
- [x] React frontend: `console/`: `screenshots/01-console.png`
- [x] REST APIs and microservices: `case-service` API: `logs/api.txt`
- [x] Testcontainers integration tests: `src/test`: `tests/junit.xml`

## Phase 0: scaffold

- [x] Repo layout, README, PROGRESS, DECISIONS, .gitignore, .gitattributes, .env.example, CI workflow

## Phase 1: local (SPECS §9)

- [x] `tests/`: test reports for every layer in §8 (unit, integration, e2e, smoke on cloud in Phase 2)
- [x] `logs/`: output of the headline check and each requirement log named in §2
- [x] `screenshots/01-...png` onward: one per screenshot named in §2
- [x] CI run on `main` green

## Phase 2: cloud (SPECS §10)

- [ ] `screenshots/01-cloud-....png` for the headline behaviour on the cloud
- [ ] `logs/` smoke output, `resources.txt`

## Phase 3: destroy (SPECS §11)

- [ ] `scripts/destroy.sh` and `scripts/verify-destroyed.sh` (exit 0) saved to `proof/phase3-destroy/`

## Phase 4: write-up

- [ ] `docs/PORTFOLIO.md`, `README.md`, `proof/README.md`, everything pushed

## Disk and cleanup (operations guide, section 0)

- [ ] Containers, volumes, images, networks of this project removed; build cache pruned; build output and cache growth removed; free space back within 2 GB of baseline
