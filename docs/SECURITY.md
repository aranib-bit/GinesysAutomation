# SECURITY

How secrets, credentials, environments and test artifacts are handled in this framework, what is protected by code, what only by convention, and the open findings. **No secret values appear in this file or may be added to it**: describe by type and file only.

> Labelling: statements marked *(exploration 2026-11-25)* come from a read-only exploration report; class and file names cited here were checked to exist on 2026-11-25. Everything else links to a detail doc.

## 1. Secrets and credentials
| Topic | Rule | Source |
|---|---|---|
| Lookup order (`com.gsl.config.Secrets`) | first non-blank wins: `-D<key>`, then an OS env var (key upper-cased, non-alphanumerics -> `_`), then `src/test/resources/env/<env>/secrets.local.properties` | `Secrets`, `EnvResolver` |
| Keys published as system properties (`Secrets.CONFIG_KEYS`) | app password, database password, PUBLICAPI client secret, remote-log WinRM/SSH passwords (app and db servers) | `Secrets.publishConfigSecrets()` called from `EnvResolver.resolve()` *(exploration)* |
| Per-user passwords | `user.<name>.password`, then the `UsersList.xlsx` cell, then `user.default.password` | `UserCredentialLoader.resolvePassword` *(exploration)* |
| Template | `src/test/resources/env/secrets.local.properties.example` is the only tracked secrets file | [CONFIGURATION_AND_ENVIRONMENTS](execution/CONFIGURATION_AND_ENVIRONMENTS.md) |
| Git ignore | `/env.local`, `src/test/resources/env/*/secrets.local.properties`, `/reports/`, `logs/` are ignored (verified in `.gitignore`); `*.log`, `*.json`, `*.html`, `test-output/` and `performance/k6/data/users/*` are also ignored *(exploration)* | `.gitignore` |
| `UserCredential.toString()` | prints the password as redacted | `UserCredential` *(exploration)* |

Rules for humans and AI agents:
- Never commit, paste, log or write a secret into a doc, prompt, issue, report or test data. Put secrets only in `secrets.local.properties`, `-D`, or an env var.
- Never hard-code credentials, tenant ids, URLs or internal hosts in code (also an `AGENTS.md` hard rule).
- Do not print the contents of MCP or tool configuration files that may carry connection strings.

## 2. Environment isolation
- `EnvResolver` order: `-Denv`, env var `env`, repo-root `env.local` (ignored), default `staging`. The name must be a constant of the closed enum `TestEnvironment` and have a folder under `src/test/resources/env/`. *(exploration; `EnvResolver`, `TestEnvironment` exist)*
- `ConfigValidator` rejects a run whose UI/API base URLs or database host do not match the host expected for the chosen environment; a missing expectation (qaprod DB) is not checked. *(exploration)*
- Tenant: `api.tenant.active` / `api.tenant.multiTenantNames`; the WebAPI host must match the UI host ([project note: WebAPI host must match UI host]).
- `qaprod` is a QA environment (no DB, `testdata.source` per its config) protected only by the host check, `db.available=no` and the Jenkins `ENV_NAME` dropdown; **no code blocks writes there**. `TODO(verify)` whether any environment is production.
- Jenkins runs one environment at a time under a Lockable Resource ([JENKINS_PIPELINE_GUIDE](execution/JENKINS_PIPELINE_GUIDE.md), [jenkins-profiles](jenkins-profiles.md)).

## 3. Jenkins
- Each environment has a Secret-file credential `gsl-secrets-<env>`; the pipeline copies it to `env/<env>/secrets.local.properties` for the run and deletes it in a `finally`. Source checkout uses a read-only GitHub credential. *(exploration; `Jenkinsfile`)*
- `archiveArtifacts reports/**` and `publishHTML` make screenshots, html captures, snapshots and logs readable by anyone with job access: treat reports as sensitive (they can contain business data and user names).

## 4. Tokens, logging and report content
- WEBAPI tokens: `WebApiSessionClient` redacts token values in logged calls and omits the login request body; covered by `WebApiTokenRedactionUnitTest`. `SessionTokenCapture` keeps captured browser tokens in memory only. `PublicApiOAuth2Strategy` caches the bearer token with an early-refresh margin. *(exploration)*
- UI input masking: `SensitiveDataMasker` masks values of fields whose names contain password/pin/otp/secret/token keywords (first characters kept); used by the logging aspect and `SeleniumUtils`. *(exploration)*
- Non-auth API bodies are logged **unredacted** apart from size trimming; limits in `ReportConfig`: `report.api.body.maxChars` (20000), `report.api.body.arrayItems` (5), `report.api.body.maxCharsOnFailure` (100000); the log file keeps the full body. *(exploration)*
- Screenshots: `screenshot.retention.days` (3), `report.screenshots.mode` (`LAST`). Reports contain real document numbers, party names and amounts.
- Network capture (`NetworkConfig`) is off by default (`enable.network.logs=false`); if enabled, request headers (including authorization headers) are captured and **not scrubbed** (`com.gsl.network`). *(exploration)* Do not enable it against shared environments without a scrubber.

### 4a. Recording API calls (discovery)
HAR files and in-run network capture hold headers (including `Authorization`/cookies) and bodies unredacted. Sanitize before storing a sample, never commit, paste or prompt a raw HAR, and use test users only ([UI_DISCOVERED_API_WORKFLOW](api/UI_DISCOVERED_API_WORKFLOW.md) section 3).

### 4b. MCP and browser tools
MCP config files hold no secrets and are never printed; analysis tools run against non-prod with test users; network views contain tokens (never paste them); intercepting proxies (mitmproxy, under evaluation) see all traffic and need a trusted certificate, so they are not used until evaluated ([MCP_TOOLING_GUIDE](ai/MCP_TOOLING_GUIDE.md)).

## 5. Database and remote access
- The framework treats the DB as **read-only by convention** (DAOs under `com.gsl.database.dao`, guardrail G11); `DatabaseManager`/`DataBaseConfig` do **not enforce** it, so the DB account's rights decide what is possible. Use a read-only role. *(exploration)* See [DATABASE](DATABASE.md) if present, otherwise [DATABASE_GUIDELINES](data/DATABASE_GUIDELINES.md).
- Remote log fetching (`com.gsl.remote`): SSH and WinRM; passwords come from `Secrets`; WinRM uses HTTP by default (`winrm.use.https=false`); `SshConnectionPool` verifies host keys unless the mode is `DISABLED`, and `OsDetector` uses a permissive verifier for a read-only probe. *(exploration)*
- TLS: `PreSuiteHealthCheck` uses a trust-all manager for its reachability probe; `acceptInsecureCerts` defaults to false. *(exploration)*
- Cross-process claim files (`FileClaimStore`, `target/claims/<env>/`) hold reservation keys only, no credentials.

## 6. Findings (type and file only; no values)
Ordered by risk, with the recommended remediation first.
1. **MCP database server config.** A tracked-nowhere tool config file at the repo root holds a full connection string, with credentials, for a staging database, and the project settings enable that server, giving tools that can insert, delete, alter and run raw SQL. **Remediate:** switch to a read-only DB role, rotate the credential, add deny rules for write tools. **A credential from this file was printed once in an exploration session's output; treat it as exposed and rotate it.**
2. **`UsersList.xlsx` committed in every env folder with non-blank passwords**, many equal to the username by a documented QA convention (counts per env in the exploration report). Conflicts with the `Secrets` design. **Remediate:** move to `user.<name>.password` / `user.default.password`, or restrict to non-shared QA accounts and document the risk.
3. **Internal database hosts committed** in `TestEnvironment.java`, `databaseconfig.properties`, `remote-log.properties`, a few Java files and docs, and in generated `graphify-out` reports.
4. **Personal and app usernames committed** (`remote-log.properties`, `config.properties`).
5. **Tracked files that should be ignored:** a run log and a hook test text file at the repo root.
6. **Network-capture headers not scrubbed** (`com.gsl.network`).
7. **Non-auth API request/response bodies logged unredacted.**
8. **DB read-only not enforced** in code.
9. **k6 scripts take admin/user passwords via `-e` values** (`performance/k6`); keep them out of shell history and CI logs.
10. **Broad ignore rules** (`*.json`, `*.html`) also hide tool config files from `git status`, so a secret in them is easy to miss.
11. WinRM over HTTP by default; trust-all TLS manager in the health check; SSO login URL blank (no SSO flow configured) and PUBLICAPI disabled with a placeholder client id.

Incident rule: if a secret reaches a file, log, report, commit or chat, rotate it first, then remove it from history and artifacts.

## 7. Rules for AI agents
- Read only what the task needs; never open credential/config files to "check" them; if a tool prints a secret, stop, do not repeat it, and tell the owner.
- No secret in prompts, plans, docs, examples, test data or commit messages; use placeholders (`CHANGE_ME`).
- Writes to application data go only through the UI/API under the task's authorization; never use MCP/DB tools to modify shared data unless the task explicitly authorizes it ([AGENTS.md](../AGENTS.md)).

## Source of Truth
`com.gsl.config.{Secrets,EnvResolver,TestEnvironment,ConfigValidator,ReportConfig,NetworkConfig}`, `UserCredentialLoader`, `UserCredential`, `WebApiSessionClient`, `SessionTokenCapture`, `PublicApiOAuth2Strategy`, `SensitiveDataMasker`, `PreSuiteHealthCheck`, `SshConnectionPool`, `OsDetector`, `FileClaimStore`, `.gitignore`, `Jenkinsfile`, exploration report 2026-11-25.

## Status
Partially Verified: class/file existence and the `.gitignore` entries were checked; behaviours marked *(exploration)* were read by an exploration agent and not re-read here. Nothing was run.

## Last Reviewed
2026-11-25

## Known Gaps
`TODO(verify)`: whether any configured environment is production; body of the header scrubbing in `com.gsl.network` (none found); per-env `UsersList.xlsx` password counts; whether `[DATABASE](DATABASE.md)` exists yet (created in the same documentation pass).
