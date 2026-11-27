# SeleniumFramework3.141_NEW

UI + API + DB automation framework for the Ginesys ERP (ExtJS), built with Java 17, Maven, TestNG, Selenium 4, RestAssured, JDBI.

## Start here
- **AI agents:** [AGENTS.md](AGENTS.md) (mandatory rules and task routing).
- **Quick reference:** [SKILL.md](SKILL.md).
- **Full documentation:** [docs/](docs/) — `architecture/`, `ui/`, `api/`, `data/`, `domain/`, `modules/`, `execution/`, `ai/`, `examples/`, `coverage/`, plus existing `conventions/`.

## Run a test (Windows)
```powershell
.\mvnw.cmd clean test -Pgv-mandatory -Denv=clone-staging -Drunmode=local
```
Profiles, filters and environments: [docs/execution/TEST_EXECUTION_GUIDE.md](docs/execution/TEST_EXECUTION_GUIDE.md).

## Add a new test
[docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md](docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md)

## Source of Truth
`pom.xml`, `src/`, `Jenkinsfile`.

## Status
Verified 2026-11-19 (not executed).

## Last Reviewed
2026-11-19

## Known Gaps
`-Drunmode=local` is needed because the shipped `browser.properties` sets `runmode=remote`.
