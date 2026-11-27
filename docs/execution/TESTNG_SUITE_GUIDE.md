# TestNG Suite Guide

## 1. Suite files
About 45 `testng*.xml` files sit in the repository root. The default `testng.xml` is `parallel="tests" thread-count="10" data-provider-thread-count="4"`. Surefire (3.2.5) uses `testng.xml` unless a profile swaps `suiteXmlFile`; `testFailureIgnore=true` so the build continues after failures.

Naming: `testng-<module>-<scope>.xml` (e.g. `testng-gv-mandatory.xml`, `testng-regression-arvoucher-phase1.xml`, `testng-ar-api.xml`, `testng-ap-ui.xml`). See [TEST_EXECUTION_GUIDE.md](TEST_EXECUTION_GUIDE.md) for profile to suite mapping.

## 2. Listeners (registered in every suite, in this order)
1. `RetryAnnotationTransformer` (with `RetryAnalyzer`, `retry.max.count`, default 0 = off).
2. `TestListener` - suite start: `LogArchiver.markRunStart()`, coverage run, `ExtentReport.initReports()`, `PreSuiteHealthCheck`; suite finish: writes `Voucher_Coverage_Results.xlsx`, `environment.json`, `summary.html`, flushes Extent and republishes `reports/latest/`, archives logs. Redirects `System.out` to the `SystemOut` logger.
3. `SuiteDataLoader` - when `testdata.source=DB`, pre-loads DB ID queues (`DbIdQueue`, keys like `AR.CREATE`) and reads voucher-type/operation combos from `mdmenu`, `mdmenuappoperation`, `mdappoperation`; warns about the `UserPool` when a `<test>` uses `@DataSupplier(runInParallel=true)`.
4. `AnnotationMethodInterceptor` - `IMethodInterceptor` applying `fw.*` filters via `TestSelectionEngine`.

API suites (`testng-ar-api.xml`, `testng-gv-api.xml`) also register `ApiParallelismListener` (data-provider threads = `min(api.parallel.threads, WEBAPI users/2)`, at least 1, default 4). `SuiteCircuitBreaker` is driven by `suite.abort.enabled` (default false).

## 3. `@FrameworkAnnotation` (method-level)
| Field | Type | Default |
|---|---|---|
| `value` | `TestAuthor` | `ARANI` |
| `module` | `MainModuleType` | `FINANCE` |
| `subModule` | `String` | `"FinanceARVoucher"` |
| `operation` / `operations` | `AppOperation` / `AppOperation[]` | `NONE` / `{}` |
| `features` | `AppFeature[]` | `{}` |
| `scopes` | `TestScope[]` (MANDATORY, SANITY, REGRESSION) | `{}` |
| `listChecks` | `ListCheck[]` | `{}` |
| `type` | `TestType` (WEB, API, MOBILE, MULTI) | `WEB` |
| `platform` | `ApiPlatform` | `WEBAPI` |
| `speeds` | `ExecutionSpeed[]` (FAST, SLOW) | `{}` |

Empty `speeds`: API tests run FAST only, everything else runs in both. Sibling annotations: `@TestCaseId("FIN-GV-ADD-COMBO")` (the data supplier appends `-NN` per invocation), `@ApiFlow`, `@LogStep`, `@AuditTrace` (method-level marker that makes `AuditLoggingAspect` log audit helpers to `logs/db-validation.log`), `@FrameworkValidation`, `@InvocationEnabled`. `features = AppFeature.AUDIT` makes a test selectable with `-Dfw.feature=AUDIT` ([AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md)). Submodule strings seen: `FinanceGenVoucher`, `FinanceAPVoucher`, `FinanceARVoucher`.

## 4. Groups and selection
TestNG `<groups>` are **not** used. Selection works through:
- `<parameter>` values or system properties `gv.group`, `gv.edit.group`, `arv.group`, `apv.group` (`MANDATORY`, `REGRESSION_PHASE1/2/3`), plus `gv.tag`, `apv.tag`.
- A few suites use `<include name="method"/>` (`testng-apvoucher.xml`, `testng-accountclass-single.xml`).
- `fw.*` and `exec.speed` filters (see the execution guide).

## 5. Parallelism
- Most suites: `parallel="none"` at suite level, `parallel="methods"` with a `thread-count` (2 or 4) per `<test>`, and `data-provider-thread-count="4"`.
- `data-provider-thread-count` **must be at suite level**; TestNG ignores it on `<test>`.
- `testng.xml`, `testng-mandatory.xml`, `testng-regression*.xml` use `parallel="tests"`, thread-count 4 to 10.
- `testng-gv-mandatory.xml` reverted to `parallel="none"` (three `<test>` blocks, threads 4/4/1): concurrent blocks caused Chrome tab crashes and session-creation timeouts on shared staging.
- AR/AP phase suites use `configfailurepolicy="continue"`. AR phase1 `thread-count=2 / dp=6`, phase2 `1 / 8`, phase3 `1 / 4`.
- Session caps live in `src/test/resources/config/execution.properties` (see [CONFIGURATION_AND_ENVIRONMENTS.md](CONFIGURATION_AND_ENVIRONMENTS.md)). Pool capacity must cover the thread count; `datafallback.userPool.backfillHeadroom` reserves spare users for backfill.

## 6. Data providers
`@DataSupplier` (test-data-supplier library) classes in `com.gsl.utils.dataprovider`: `MergedFinGeneralVoucherDataSupplier` (`FinanceGeneralVoucherData`, `runInParallel=false`; `FinanceGeneralVoucherDataApi`, `true`), `MergedFinApVoucherDataSupplier` (`FinanceApVoucherData`), `MergedFinArVoucherDataSupplier`, and others. The supplier switches on `testdata.source` and on the test **method name** to pick a `TestDataSource<T>`. A data-load failure becomes a `SkipException` plus a `[DataProvider Failure]` Extent entry. See `docs/data/TEST_DATA_ARCHITECTURE.md`.

## 7. Adding a test to a suite
1. Annotate the method (`@FrameworkAnnotation`, `@TestCaseId`, `@Test(dataProvider=..., dataProviderClass=...)`).
2. Add the class to the right `testng-*.xml` (or rely on package inclusion if the suite uses packages).
3. If a new profile is needed: add it in `pom.xml`, add the id to `allowedProfiles()` in the `Jenkinsfile`, and a row in `docs/jenkins-profiles.md`.

## Source of Truth
`testng*.xml`, `com.gsl.listeners.*`, `com.gsl.annotations.FrameworkAnnotation`, `pom.xml`, `src/test/resources/config/execution.properties`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
- Exact class/package lists per suite not enumerated here.
- Whether every `<test>` block sets `data-provider-thread-count` at suite level was not re-checked file by file.
