# AI usage

This repository was built with Claude Code (Anthropic's coding agent) working from `CLAUDE.md` and `SPECS.md`.

- **What the tool did:** scaffolded the services, BPMN model, console, compose file, scripts, Terraform and Helm chart, and wrote the tests.
- **How the output was checked:** every claim in the proof comes from a script run against the real stack (`scripts/test-all.sh`, `scripts/headline.sh`). The unit tests, the Testcontainers workflow test against real MySQL, Redis, Kafka and Zeebe, and the Playwright test must pass before a phase is committed. A concurrency bug (lost updates between the submit call and the job workers) was found by the headline run and fixed with targeted updates.
- **Review:** configuration choices that deviate from the brief are listed with their reason in `docs/DECISIONS.md`. Cloud resources were created only from `infra/` and checked for removal with `scripts/verify-destroyed.sh`.
