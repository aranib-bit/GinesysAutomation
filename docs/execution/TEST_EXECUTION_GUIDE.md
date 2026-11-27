# Test Execution Guide

How to build, run, filter and debug tests. All commands are run from the repository root (`SeleniumFramework3.141_NEW`). See also [TESTNG_SUITE_GUIDE.md](TESTNG_SUITE_GUIDE.md), [CONFIGURATION_AND_ENVIRONMENTS.md](CONFIGURATION_AND_ENVIRONMENTS.md) and [LOGGING_AND_REPORTING.md](LOGGING_AND_REPORTING.md).

## 1. Machine prerequisites (Windows)
- `mvn` and `JAVA_HOME` are **not** on PATH on the developer machine. Use the wrapper `.\mvnw.cmd` (downloads Maven 3.9.9) with JDK 17, or the IntelliJ-bundled Maven plus a JDK 17 (not the IntelliJ JBR).
- Java 17, Selenium 4.49.0, TestNG 7.4.0 (`pom.xml` is the source of truth for versions; the old `SKILL.md` table is stale).
- Never launch long test JVMs from inside Claude's own process tree (they die with the session). Start them through a separate terminal tab or WMI.

## 2. Pick the environment
`-Denv=<name>` selects `src/test/resources/env/<name>/`. Resolution order: `-Denv`, OS env var `env`, repo-root file `env.local`, default `staging`. Runnable folders today: `staging`, `clone-staging`, `qaprod`, `feature-01` to `feature-08`. Details in [CONFIGURATION_AND_ENVIRONMENTS.md](CONFIGURATION_AND_ENVIRONMENTS.md).

## 3. Run a profile
Each Maven profile only swaps the TestNG suite file (and some `systemPropertyVariables`).

```powershell
.\mvnw.cmd clean test -Psmoke -Denv=clone-staging -Drunmode=local
.\mvnw.cmd clean test -Pgv-mandatory -Denv=clone-staging -Drunmode=local
.\mvnw.cmd clean test -Par-mandatory -Denv=clone-staging -Drunmode=local
.\mvnw.cmd clean test -Pap-mandatory -Denv=clone-staging -Drunmode=local
.\mvnw.cmd clean test -Par-regression-phase1 -Denv=clone-staging -Drunmode=local -Dbrowser=firefox
```

`browser.properties` ships `runmode=remote`, so a local browser needs `-Drunmode=local` (or edit the file). Other `RunMode` values: `docker_grid`, `remote`, `mobile`, `browserstack`, `lambdatest`.

### Profiles (from `pom.xml`)
| Area | Profile ids |
|---|---|
| Smoke | `smoke`, `ap-smoke` |
| Mandatory | `mandatory`, `ap-mandatory`, `ar-mandatory`, `ar-ap-mandatory`, `gv-mandatory`, `gv-edit-mandatory` |
| AR regression | `ar-regression-phase1`, `-phase2`, `-phase3` |
| AP regression | `ap-regression-phase1`, `-phase2`, `-phase3` |
| GV regression | `regression-generalvoucher-phase1`, `-phase2`, `-phase3`, `regression-generalvoucher-edit-phase1` |
| Generic regression | `regression`, `regression-phase1`, `-phase2`, `-phase3` |
| UI validation | `ar-ui`, `ap-ui`, `gv-ui` |
| API | `ar-api`, `gv-api` |
| Misc | `general-voucher`, `gv-edit`, `apvoucher`, `accountclass-single`, `list-verify`, `gridcolumnmenu-smoke`, `verify-gv-p2-skips`, `verify-site-fix`, `cpd` (copy/paste detector, `mvn -Pcpd verify`) |

Group selection inside a suite uses system properties set by the profile or the suite XML: `gv.group`, `gv.edit.group`, `arv.group`, `apv.group` with values `MANDATORY`, `REGRESSION_PHASE1`, `REGRESSION_PHASE2`, `REGRESSION_PHASE3`.

## 4. Filter what runs (`AnnotationMethodInterceptor`)
Reads `@FrameworkAnnotation` (see [TESTNG_SUITE_GUIDE.md](TESTNG_SUITE_GUIDE.md)):

| Property | Meaning |
|---|---|
| `-Dfw.module`, `-Dfw.subModule`, `-Dfw.group` | module, submodule, group |
| `-Dfw.operation=ADD,MODIFY` | operations |
| `-Dfw.feature`, `-Dfw.scope`, `-Dfw.listCheck` | feature (`AppFeature`: APPROVAL, AUDIT, ATTACHMENT, LIST_VIEW, ROLE, PROFILE), scope (MANDATORY/SANITY/REGRESSION), list check. **`-Dfw.feature=AUDIT` alone is an audit-only run**: `ValidationSwitches.auditOnly()` forces UI validation off and `skipNonAudit()` skips non-audit steps (it is not audit-only if other features are listed). Only four GV tests are tagged AUDIT today; see [AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md) |
| `-Dfw.type=API,WEB`, `-Dfw.apiPlatform` | test type / API platform |
| `-Dexec.speed=FAST\|SLOW` | speed tier; API tests are FAST only |
| `-Dfw.unannotated=include` | include tests without the annotation |
| `-Dfw.selection.dryRun=true` | write the selection manifest only (`target/execution/`) |

With no `fw.*` property set everything runs **except** API tests nobody asked for (`isUnrequestedApi`). API run example:

```powershell
.\mvnw.cmd test -Par-api -Denv=clone-staging -Dtestdata.source=API -Dfw.type=API -Darv.group=REGRESSION_PHASE1
.\mvnw.cmd test -Pgv-api -Denv=clone-staging -Dtestdata.source=API -Dfw.type=API -Dgv.group=MANDATORY
```

Re-run only certain data rows: `-Dapi.rows=createArVoucherViaApi:9`, `-Dgv.onlyIndexes=...`, `-Darv.onlyIndexes=...`.

## 5. Single test / unit tests
```powershell
.\mvnw.cmd -o test -Denv=clone-staging -Dtest=UiValidationStandardsTest,ColdStartTimeoutTest -Dsurefire.failIfNoSpecifiedTests=false
```
- Many classes under `src/test/java/com/tests` are pure unit tests (`ApiAssertUnitTest`, `ApiEnvelopeUnitTest`, `ApiSchemaValidatorUnitTest`, `EnvConfigTest`, `DocSchemeResolverTest`, `UiValidationStandardsTest`...). **Always run unit tests with `-Denv=clone-staging`.**
- TODO(verify): the repo docs rely on `-Dtest` overriding the pom's hardcoded `suiteXmlFiles` with surefire 3.2.5. It has not been confirmed as a guarantee; if `-Dtest` runs the whole suite, use a dedicated profile or IntelliJ's TestNG runner.
- Do not use `-DsuiteXmlFile=...`: the pom hardcodes the suite per profile. (`testng-smoke.xml`'s own comment suggests it; it does not work.)

## 6. Re-run policy
Verify a fix by re-running **only the failed scenarios** (same profile with `-Dapi.rows`/`-Dfw.*` filters or a dedicated `verify-*` profile). Do **not** follow with a full-suite run unless the user asks.

## 7. JVM and environment gotchas
- `test.jvm.args` in `pom.xml` (override with `-Dtest.jvm.args="..."`) contains `-Djdk.net.unixdomain.tmpdir=${project.build.directory}`. This fixes "Unable to establish loopback connection" caused by broken AF_UNIX socket files in the user Temp folder. Keep it.
- It also carries the AspectJ `-javaagent` (for `LoggingAspect`), UTF-8, G1GC, `MaxRAMPercentage=60`, heap dump to `target/heapdumps`, GC log to `target/gc.log`.
- `@DataSupplier(runInParallel=true)` is **incompatible with session reuse**: it spawns short-lived per-method pools whose threads die holding `UserPool` users. Keep it `false` unless `SessionPool`/`SuiteDataLoader` account for it (`UserPairDataSupplier`, `MergedAccountClassLifecycleDataSupplier` are the exceptions).
- `-Dmax.concurrent.sessions=N` overrides the per-OS session caps (`execution.properties`: Linux 5, Windows 2).
- Never call `HomePage.logoutFromApplication()` directly in tests; use `SessionManager` (direct calls caused stale navigation cache and user-pool leaks).

## 8. Where results go
`reports/runs/<runId>/` (`runId = yyyyMMdd_HHmmss`): `index.html`, `summary.html`, `Voucher_Coverage_Results.xlsx`, `environment.json`, `logs.zip`, `finance/`, `live/run_delta.ndjson`, `screenshots/`, `html-captures/`, `snapshots/`. `reports/latest/index.html` is refreshed on every flush. See [LOGGING_AND_REPORTING.md](LOGGING_AND_REPORTING.md).

## 9. Debugging a failed run
1. Open `reports/runs/<runId>/index.html`; click the test in the left list (the side bar then hides automatically; **Show side bar** brings it back); read the failure's Root Cause category and screenshot, then the node tree: step titles carry a duration suffix, and sub-nodes (e.g. `Validation Summary`, `Audit Trail`) are content nodes ([LOGGING_AND_REPORTING](LOGGING_AND_REPORTING.md) section 3.1; per-level DB summaries: [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) section 8.1; audit sections: [AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md) section 6a).
2. Open `logs.zip` (`business.log`, `ui-actions.log`, `db-validation.log`, `diagnostics.log`, `framework.log`, `trace.log`).
3. Check `environment.json` for env/browser/session cap and `live/run_delta.ndjson` for per-test rows.
4. Prefer capturing page state (diagnostics) over raising timeouts. Do not mask a warning by raising a threshold.

## Source of Truth
`pom.xml` (profiles, `test.jvm.args`), `testng*.xml`, `com.gsl.listeners.AnnotationMethodInterceptor`, `com.gsl.config.EnvResolver`, `src/test/resources/config/execution.properties`, `docs/jenkins-profiles.md`.

## Status
Partially Verified (commands taken from pom/Jenkinsfile/docs; not executed during writing).

## Last Reviewed
2026-11-19

## Known Gaps
- `-Dtest` vs `suiteXmlFiles` precedence unverified.
- Profile list should be re-checked against `pom.xml` after any profile change (Jenkinsfile `allowedProfiles()` must stay in sync).
