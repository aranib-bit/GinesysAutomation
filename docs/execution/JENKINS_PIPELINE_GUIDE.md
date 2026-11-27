# Jenkins Pipeline Guide

Declarative `Jenkinsfile` (about 320 lines) in the repo root. Companion: `docs/jenkins-profiles.md` (job name to profile table, source repo and credential ids).

## 1. Parameters
- `MAVEN_PROFILE` (string): default from `pickDefaultProfile(JOB_NAME)`. A job name with `REGRESSION-P<n>` plus `AR-`/`AP-`/`GV-` picks the matching regression profile; `AR-UI-VALIDATION`-style names pick `ar-ui`/`ap-ui`/`gv-ui`; `*-MANDATORY` picks the mandatory profile; fallback `ap-mandatory`.
- `ENV_NAME` (choice): `staging`, `clone-staging`, `feature-01..08`, `qaprod`.
- `BROWSER` (choice): `chrome`, `firefox`, `edge`. One build = one browser; run the job three times for all browsers.
- `allowedProfiles()` lists 16 permitted profiles (three mandatory, nine regression, `gv-edit-mandatory`, `ar-ui`, `ap-ui`, `gv-ui`). Anything else fails in `Init`. **Keep it in sync with `pom.xml`.**
- `tools { jdk 'jdk17' }`, `timestamps()`.

## 2. Workspace
`customWorkspace` = `<GINESYS_HOME>\<env>` (global env var; fallback relative `GinesysAutomation\<env>`). All jobs for one environment share it - no per-job folder.

## 3. Stages
1. `Init` - validates parameters; computes `LOCK_RESOURCE`, `GRID_PROJECT=grid-<env>`, `GRID_PORT = 4500 + index`, `VNC_PORT = 7950 + index`; sets build display name `#N <env> | <browser>`.
2. `Environment` - takes a Lockable Resource lock (env name; `staging` uses `staging-slot`). Inside:
   - `Checkout` (`checkout scm`).
   - `Start Selenium Grid` (PowerShell): checks Docker, runs `docker compose -p grid-<env> -f docker/docker-compose.selenium-grid.yml up -d` if not running, polls `http://localhost:<GRID_PORT>/status` up to 90 s.
   - `Run Tests`: copies secret file `gsl-secrets-<env>` to `src\test\resources\env\<env>\secrets.local.properties`, runs
     `.\mvnw.cmd clean test -P%MAVEN_PROFILE% -Denv=%TARGET_ENV% -Dbrowser=%TARGET_BROWSER% -Ddocker.grid.url=http://localhost:%GRID_PORT%/wd/hub -Drunmode=docker_grid -Dheadless=true`, and always deletes the secrets file in `finally`.
3. `post.always` (still under the lock): `junit target/surefire-reports/*.xml` (allow empty), `archiveArtifacts reports/**`, `publishHTML` (`reports/latest/index.html`, name "Extent Report", `keepAll`), then `docker compose ... down` for that env's grid. `publishHTML` is called once per build on purpose (duplicate sidebar links otherwise).

## 4. Reports path
No copy-back step: reports are written directly to `<GINESYS_HOME>\<env>\reports\runs\<runId>` and the framework refreshes `reports\latest`. The old per-profile subfolders were dropped so all profiles land uniformly.

## 5. Source and credentials
Repo `https://github.com/aranib-bit/GinesysAutomation.git`, branch `*/GinesysAutomation`, credential `gsl-github-ginesys` (from `docs/jenkins-profiles.md`). Secrets: Secret-file credentials `gsl-secrets-<env>`. Docker: `DOCKER_HOST=tcp://localhost:2375`; `DOCKER_EXE`/`DOCKER_CONFIG` overridable by global env vars (hardcoded fallbacks exist).

## 6a. Profiles runnable from Jenkins (updated 2026-11-26)
`allowedProfiles()` now has 25 ids: the 16 voucher profiles plus one job per master, like the Finance voucher jobs, and the API/list suites: `vendor-create`, `customer-create`, `channel-create`, `subledger-other-create`, `subledger-employee-create`, `subledger-master-all`, `ar-api`, `gv-api`, `list-verify`. `pickDefaultProfile(jobName)` maps job names to them (`SeleniumFramework-Vendor-Create`, `-Customer-Create`, `-Channel-Create`, `-SubLedger-Other`, `-SubLedger-Employee`, `-SubLedger-Master-All`, `-AR-API`, `-GV-API`, `-List-Verify`); the Jenkins jobs themselves still have to be created in Jenkins against this Jenkinsfile (not done here, not run in Jenkins).
The remaining pom profiles are deliberately local-only and listed in `JenkinsProfileSyncTest.LOCAL_ONLY` (`accountclass-single`, `ap-smoke`, `apvoucher`, `ar-ap-mandatory`, `cpd`, `general-voucher`, `gridcolumnmenu-smoke`, `gv-edit`, `mandatory`, `regression`, `regression-generalvoucher-edit-phase1`, `regression-phase1/2/3`, `smoke`, `vendor-conditional`, `verify-gv-p2-skips`, `verify-site-fix`).
**Guard:** `com.tests.config.JenkinsProfileSyncTest` (offline, run with `-Denv=clone-staging -Dtest=JenkinsProfileSyncTest`; 3/3 passed 2026-11-26) fails when an allowed profile is missing from `pom.xml`, when a pom profile is neither allowed nor in `LOCAL_ONLY`, or when `pickDefaultProfile` returns a profile `allowedProfiles()` rejects. Procedure for adding one: [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 9a.
Caveat: `qaprod` has no DB; master suites using DB data sources fail fast there (see `docs/jenkins-profiles.md`).

## 6. Not present
No email/notification step; no Windows OS parameter (Linux grid only; see `docs/windows-grid-readiness.md`).

## 7. Troubleshooting
- "profile not allowed": add it to `allowedProfiles()`.
- Grid not ready within 90 s: check Docker daemon and port collision (`GRID_PORT`).
- Lock waits: another build holds the same env lock; expected.
- Secrets file missing: the Jenkins credential `gsl-secrets-<env>` must exist.
- DB-mode profiles on `qaprod` fail fast ("DB disabled by config").

## Source of Truth
`Jenkinsfile`, `docs/jenkins-profiles.md`, `docker/docker-compose.selenium-grid.yml`, `pom.xml` profiles.

## Status
Partially Verified (Jenkinsfile read via summary, not executed)

## Last Reviewed
2026-11-19

## Known Gaps
Full job-name table is only in `docs/jenkins-profiles.md`; hardcoded Docker fallback paths not listed.
