# Configuration and Environments

## 1. Config mechanism
Owner library interfaces in `com.gsl.config`, accessed through `ConfigFactory` (cached in `ConfigCache`), all `LoadType.MERGE`. Precedence, highest first:
1. `-D` system properties
2. `env/${env}/secrets.local.properties` (only `FrameworkConfig`, `ApiConfig`)
3. `src/test/resources/env/<env>/<name>.properties`
4. `src/test/resources/config/<name>.properties`
5. `@DefaultValue` on the interface method

Not every key exists at every level. Interfaces with env-level override: `FrameworkConfig` (`config.properties`), `BrowserConfig` (`browser.properties`), `ReportConfig` (`report.properties`), `ApiConfig` (`api.properties`). Others: `DataBaseConfig`, `DiagnosticsConfig`, `RemoteLogConfig`, `AppLogPathsConfig`, `ExecutionConfig`, `WaitConfig`, `NetworkConfig`, `FinanceConfig`, `FakerConfig`, `PartyDataConfig`, `ExcelDataConfig`.

Rule: **no hardcoded URLs, credentials, tenant values, absolute paths (`D:\...`) or timeouts in code.** Runtime and temp directories are derived from the project location. Values change in config/Excel, never as code literals.

## 2. Environment selection
`EnvResolver`: `-Denv` -> OS env var `env` -> `env.local` file in repo root (`env=<name>`, gitignored) -> default `staging`. The name is validated against the `TestEnvironment` enum and the folder `src/test/resources/env/<name>/` must exist. Enum: `staging`, `clone-staging`, `feature-01..08`, `mnt-01`, `oracle-staging`, `oracle-mnt`, `qaprod`. Folders present today: `staging`, `clone-staging`, `qaprod`, `feature-01..08` (feature creds/tenants are still `CHANGE_ME`). `TestEnvironment` also stores the expected UI host, DB host and DB name as a sanity check (UI host and API host must match; a mismatch once caused API "success" with records landing in a different DB).

Each env folder: `api.properties`, `app-log-paths.properties`, `config.properties`, `databaseconfig.properties`, `diagnostics.properties`, `remote-log.properties`, `secrets.local.properties`; optional `report.properties`, `browser.properties`, `wait.properties`, `finance.properties`, and `data/` (Excel workbooks: `MasterTestData.xlsx`, `UsersList.xlsx`, `Finance/*.xlsx`, `Inventory/*`, `Procurement/*`; `staging` and `qaprod` have them).

## 3. Secrets
Template: `src/test/resources/env/secrets.local.properties.example`. Keys: `apppassword`, `databasepassword`, `publicapi.clientSecret`, `remote.app.server.winrm.password`, `remote.app.server.ssh.password`, `remote.db.server.winrm.password`, `remote.db.server.ssh.password`, `user.default.password`, optional `user.<name>.password`. Lookup (`Secrets.find`): `-D<key>` -> env var (key upper-cased, non-alphanumerics to `_`) -> `env/<env>/secrets.local.properties`. Never commit secrets; never echo them in logs or chat. Jenkins copies a Secret-file credential `gsl-secrets-<env>` into place and deletes it afterwards.

## 4. Key `FrameworkConfig` / run switches
| Key | Meaning |
|---|---|
| `url`, `timeout`, `appusername`, `apppassword` | app under test |
| `testdata.source` | `EXCEL`, `DB`, `API` - **how data is gathered only** (not whether a test runs via UI/API) |
| `db.available` | `yes`/`no`; `no` -> `DatabaseManager` refuses (`DbDisabledException`), `validation.db.enabled` forced off |
| `validation.nodb.mode` | `API` (default) or `SKIP`: replacement when no DB |
| `validation.ui.enabled`, `validation.api.enabled`, `validation.db.enabled` | run the validation at all (default yes); each is a `ValidationSwitches.Area` (UI/API/DB) with a matching `report.validation.<area>.enabled` report-detail switch |
| `validation.audit.enabled` | default yes; **not** an `Area` and has **no** report switch: read via `ValidationSwitches.auditEnabled()`; gates the API "API Audit Validation" steps and Delete's audit-trail step. It does **not** turn off the aud2 pass inside "Database Snapshot Validation" (that follows `validation.db.enabled`/`db.available`). Only an `@DefaultValue`, in no properties file. See [AUDIT_CHECK_GUIDE](../ai/AUDIT_CHECK_GUIDE.md) |
| `db.creation.tolerance` | seconds allowed between the UI Save time and `finvchmain.creation_dt` (`FinanceConfig`, `@DefaultValue("60")`; `config/finance.properties` sets 30). Precedence: `-D` > `env/<env>/finance.properties` > `config/finance.properties`. Never hard-code or raise it to hide a failure ([DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.1b) |
| `audit.api.wait.seconds` | default 15; how long `AuditApiReader.awaitNewVersion` polls (1 s steps) for the new audit version; warns and continues on timeout. Only an `@DefaultValue` |
| `validation.api.level` | `BLOCKING` (default), `STAGED`, `REPORT_ONLY` |
| `api.parallel.threads`, `api.rows`, `userpool.excluded.usernames`, `grid.multisort.max.columns` | misc |

Keep three things independent: **data source** (`testdata.source`), **run mode** (UI/WebAPI/PublicAPI/mobile via `fw.type`/`runmode`), **validation** (`validation.*`). `report.validation.ui|api|db.enabled` (in `report.properties`) only controls how much shows in the report; the validation still runs and still fails the test.

`qaprod`: `db.available=no`, `testdata.source=API`; DB-mode `*-mandatory`/`*-regression-*` profiles fail fast with "DB disabled by config"; `api.tenant.active` is `CHANGE_ME` on purpose.

## 4a. Other config files (`src/test/resources/config/`)
`api`, `browser`, `config`, `databaseconfig`, `diagnostics`, `exceldata` (Excel path keys resolved to `env/<env>/data/...` by `EnvExcelPathConverter`), `execution`, `faker`, `finance`, `network`, `party`, `remote-log`, `report`, `wait`. Highlights:
- `execution.properties`: `max.concurrent.sessions.linux=5`, `.windows=2`, `pool.warn.at.seconds=300`, `pool.acquire.timeout.seconds=600`, `session.max.lease.rows=10`, `session.max.lease.seconds=600`, `session.borrow.timeout.seconds=1800`, `session.headed.coldstart.maxconcurrent=2`, `webdriver.command.readtimeout.seconds=180`, `suite.abort.*`, `retry.max.count=0`.
- `wait.properties`: pageload 30s, componentready 20s, interaction 10s, short 3s, popup 30s, mask polling, `selectdoc.*` keys.
- `finance.properties` (staging): `finance.backdate.max.days=58`, `docscheme.test.names=AR AP Test,GV Test`, `docscheme.min.headroom=1`, `subledger.selection.mode=NATIVE`.
- `databaseconfig.properties`: Hikari pool `MaximumPoolSize=15`, `MinimumIdle=5`, `ConnectionTimeout=30000` (property spellings as in the file).
- `api.properties`: `webapi.*`, `publicapi.*`, `backfill.*`, `datafallback.*`, `approval.*`, `docscheme.*`, `api.tenant.*`. Defaults mostly live in `@DefaultValue` on `ApiConfig`.

## 5. Browser configuration (`BrowserConfig`)
`browser` (chrome/firefox/edge), `runmode` (`LOCAL`, `REMOTE`, `DOCKER_GRID`, `MOBILE`, `BROWSERSTACK`, `LAMBDATEST`), `headless`, `incognito`, `acceptInsecureCerts`, `browser.window.width=1366`, `browser.window.height=768` (same for local/Docker/grid - viewport divergence broke popup clicks before), `viewport.enforcer.enabled`, `grid.url`, `docker.grid.url`, `target.os` (`linux`/`windows`).
- The shipped `browser.properties` sets `runmode=remote` and a `remoteurl` key that no code reads; code reads `grid.url`/`docker.grid.url`. Local runs need `-Drunmode=local`.
- `ViewportEnforcer` sets the window size then pins the viewport (CDP for Chrome/Edge, BiDi for Firefox) and throws if the inner size mismatches; skipped in LOCAL mode unless overridden.
- Docker grid: `docker/docker-compose.selenium-grid.yml` (image `selenium/standalone-all-browsers:4.49.0-20260909`, `SE_NODE_MAX_SESSIONS=5`). Windows grid is deferred - see `docs/windows-grid-readiness.md`.

## 6. Local vs Jenkins
Jenkins passes `-P<profile> -Denv=<ENV_NAME> -Dbrowser=<BROWSER> -Ddocker.grid.url=http://localhost:<GRID_PORT>/wd/hub -Drunmode=docker_grid -Dheadless=true` and injects secrets from a credential. See [JENKINS_PIPELINE_GUIDE.md](JENKINS_PIPELINE_GUIDE.md).

## Source of Truth
`com.gsl.config.*`, `com.gsl.config.EnvResolver`, `com.gsl.config.Secrets`, `src/test/resources/config/*.properties`, `src/test/resources/env/**`, `docker/docker-compose.selenium-grid.yml`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
- Each `@Sources` list of the less-used config interfaces was not checked.
- Other environments' `api.properties`/`config.properties` were not read.
