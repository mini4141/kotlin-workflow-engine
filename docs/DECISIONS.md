# Decisions

One line each: date, decision, reason.

- 2026-12-07 Spring Boot 3.5.16 and Kotlin 2.2 with Gradle 8.14 (wrapper committed); reason: Spring Boot 3 line is the requirement and 3.5 is its latest release.
- 2026-12-07 Camunda 8.8 single `camunda/camunda` image (Zeebe, Operate, REST API in one) with Elasticsearch 8.19 as secondary storage; reason: Operate needs it, and the 8.8 image replaces the separate Zeebe, Operate and Tasklist images.
- 2026-12-07 Camunda Java client via `camunda-spring-boot-starter` 8.8 (`@JobWorker`, `@Deployment`); reason: the old `spring-boot-starter-camunda-sdk` coordinates are relocated.
- 2026-12-07 The approval step is a message catch event ("Await decision") followed by an "Approve" service task; reason: the decision endpoint publishes a message correlated by case id, which avoids the user-task APIs and keeps the model to three visible steps.
- 2026-12-07 Job workers update MySQL with targeted `UPDATE` queries; reason: the submit call and the workers write the same row concurrently and a whole-entity save lost updates (found in the headline run).
- 2026-12-07 The `cases` table has two extra columns, `risk_score` and `instance_key`; reason: the console shows the score and the proof links the case to its Camunda process instance.
- 2026-12-07 Local images: Redpanda for Kafka, `mysql:8.4`, `redis:7.4`; reason: as listed in SPECS.md. The Testcontainers test uses `apache/kafka` because Testcontainers has a first-class module for it.
- 2026-12-07 Host ports are 53306 (MySQL), 56379 (Redis), 59092 (Kafka), 18080/26500 (Camunda), 18081 (case service), 18082 (notifications), 18083 (risk stub), 13000 (console); reason: stay clear of other projects' containers on this PC.
- 2026-12-07 Jars are built on the host (`./gradlew bootJar`) and copied into a JRE image; reason: avoids a Gradle download and cache inside every image build.
- 2026-12-07 The integration test starts an Elasticsearch container next to Zeebe; reason: Camunda 8.8 does not start without secondary storage when authentication is on (`none` and in-memory H2 were tried and rejected by the image).
- 2026-12-07 Playwright drives the Edge or Chrome already on the PC (`executablePath`, no browser download); reason: avoids a 150 MB download that would have to be cleaned up.
- 2026-12-07 No toolchains were installed with `winget`; Gradle 8.14.3 was used from a scratch folder only to generate the wrapper and then deleted.
- 2026-12-07 EKS uses two t3.medium nodes, not one; reason: Zeebe, Elasticsearch, a Redpanda pod and four services request about 4.5 GB.
- 2026-12-07 Kafka on EKS is a Redpanda pod, not MSK Serverless; reason: lower cost and the same image as the local stack.
- 2026-12-07 Camunda, Elasticsearch and Redpanda on EKS use emptyDir, not PVCs; reason: avoids the EBS CSI add-on for a 30 minute showcase.
- 2026-12-07 The node role (launch template with metadata hop limit 2) gives the case service S3 access, scoped to one bucket; reason: simpler than IRSA.
- 2026-12-07 Cloud UIs are reached with kubectl port-forward, no load balancers; reason: nothing public to forget in destroy.
