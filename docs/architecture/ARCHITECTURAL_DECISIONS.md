# Architectural Decisions

Detailed rationale for decisions summarised in `../ai/DECISION_LOG.md`. Add an entry when a decision changes how future code must be written.

| Decision | Context | Chosen approach | Reason | Consequences |
|---|---|---|---|---|
| UI abstraction | ExtJS ERP, many near-identical voucher screens | Page + component classes, generic voucher bases (CRTP), nested `Loc` | Reuse and consistent behaviour | New voucher-like pages extend `VoucherListPageBase` etc. |
| Locators | ExtJS dynamic ids; spans padded with whitespace | Label-anchored xpath with `normalize-space()`, window-scoped | Stable across runs (`text()=` failed for SELECT) | No numeric ids / absolute xpath / positional `[n]` unless proven |
| Native UI over ExtJS injection | Injecting `Ext.*` mutated state unrealistically | Selenium Actions + DOM xpaths | Tests what a user does | `Ext.*` JS only for reads/waits/grid jump helpers in `JavascriptExecutorUtils` |
| UI text in enums | Labels change between releases; Excel is user-editable | Java enums (`CommonButton`, `*Label`) | One-place change; Excel cannot break UI contract | See `../ui/ENUM_AND_LABEL_STANDARDS.md` |
| Test data source | Excel, DB, API all needed | `testdata.source` EXCEL/DB/API, orthogonal to run mode and validation | Flexibility without mixing concerns | Never infer UI-vs-API execution from the data source |
| DB access | Shared environments | Read-only JDBI/Hikari; writes via UI/API only | Safety | Back-fill through API; `db.available=no` supported (qaprod) |
| Sessions | Login cost, licence limits | `SessionPool` + `SessionManager` + `UserPool` | Reuse, starvation detection | Never call logout directly in tests |
| Waits | ExtJS masks cause false positives | `WaitConfig` driven; mask check uses `document.elementFromPoint()` topmost test | Remove false `LoaderStillInProgressException` | Do not raise timeouts to silence warnings |
| API layering | ~40 endpoints | Endpoint registry → factory → client → service; POJO bodies | Consistency, contract tests (`ApiPojoStandardGuardTest`) | New endpoint touches 4 layers (see `../api/`) |
| Config | Many environments | Owner interfaces, MERGE policy, `env/<name>/` | Separation, no hardcoding | Precedence: `-D` > secrets > env file > default file > `@DefaultValue` |
| Validation switches | Need to run without DB or UI checks | `validation.*.enabled` (env) + `report.validation.*.enabled` (report) | Decouple running from reporting | Framework `no` = skipped; report `no` = only failures shown |
| Parallelism | Staging server crashes under load | `parallel="none"` + per-test method threads | Stability (Chrome tab crashes seen) | `data-provider-thread-count` must be at suite level |
| Selection | CI needs stage filters | `@FrameworkAnnotation` + `-Dfw.*` via `AnnotationMethodInterceptor` | Filter without editing XML | API tests excluded unless requested |

## Source of Truth
`../conventions/*.md`, `pom.xml`, `src/main/java/com/gsl/config/*`, memory notes (2026-08 → 2026-11).

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
Decisions about k6 integration and approval workflow are in `../modules/finance/APPROVAL_WORKFLOW.md` and the performance docs, not repeated here.
