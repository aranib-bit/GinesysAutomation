# AI Task Workflow

Every AI task on this framework follows this workflow. `../../AGENTS.md` is the mandatory entry point; this file is the process detail.

```mermaid
flowchart TD
    A[Receive task] --> B[Understand requirement + inputs]
    B --> C[Read AGENTS.md]
    C --> D[Classify task and read routed docs]
    D --> E[Inspect actual source - code beats docs]
    E --> F[Find a similar existing implementation]
    F --> G[Impact analysis]
    G --> H[Plan - written for non-trivial changes]
    H --> I[Implement with existing abstractions]
    I --> J[Compile, then smallest relevant run]
    J --> K{Passed?}
    K -- No --> L[Diagnose from report / logs / RootCause - no timeout raising]
    L --> J
    K -- Yes --> M[Re-run only the failed scenarios - no follow-up full run]
    M --> N[Update docs if architecture/convention changed]
    N --> O[Report: files, validation actually run, gaps]
```

## 1. Task classification and reading list
| Task | Read |
|---|---|
| New test from scratch (screenshot + use case) | `NEW_TEST_FROM_SCRATCH_GUIDE.md`, `../conventions/naming-conventions.md`, `../conventions/test-quality-guardrails.md`, then UI/API/data docs below |
| UI (page, locator, popup) | `../ui/LOCATOR_CREATION_GUIDE.md`, `../ui/ENUM_AND_LABEL_STANDARDS.md`, `../ui/UI_AUTOMATION_ARCHITECTURE.md`, `../ui/WAIT_AND_SYNCHRONIZATION.md`, module doc |
| API (endpoint, payload, validation) | `../api/API_AUTOMATION_ARCHITECTURE.md`, `../api/API_CLIENT_STANDARDS.md`, `../api/PAYLOAD_AND_SCHEMA_GUIDE.md`, `../conventions/api-pojo-standard.md` |
| Test data / DB | `../data/TEST_DATA_ARCHITECTURE.md`, `../data/DATA_SELECTION_RULES.md`, `../data/DATABASE_GUIDELINES.md` |
| Run / debug | `../execution/TEST_EXECUTION_GUIDE.md`, `../execution/LOGGING_AND_REPORTING.md` |
| Business rule question | `../domain/ERP_BUSINESS_RULES.md`, `../modules/finance/*` |
| Hybrid | UI + API + data + DB docs, `../examples/HYBRID_TEST_EXAMPLE.md` |

## 2. Rules during the workflow
- **Code graph (graphify) is a starting map, not the truth.** `graphify-out/GRAPH_REPORT.md` (regenerate with `/graphify`) is good for the first analysis: god nodes, communities, who depends on what. It is built from one commit and does not see uncommitted or untracked work, so before relying on it run `git status` / `git diff --stat` / `git ls-files -o --exclude-standard src` and read the actual files for anything you will touch or copy. Compare the commit named in the report with `git log -1`; if they differ, or the area has uncommitted changes (new master/Vendor/SubLedger classes were untracked when this was written), treat the graph as stale for that area.
- **Inspect source first.** Docs go stale (see Known Gaps); cite the class you read.
- **Find a similar implementation** (e.g. `CreateGeneralVoucher` for UI create, `ApVoucherApiTest` for API) and copy its *pattern*, not its IDs or data.
- **Plan** non-trivial work in a short list: files to create/change, layers touched, run command, risks.
- **Utility placement:** generic mechanics vs domain logic (`../conventions/utility-layering.md`).
- **Diagnose, do not mask:** on a flake, capture page state/diagnostics and fix the detection or cause. Never raise a timeout or threshold to silence a warning.
- **No hardcoding:** values come from config / Excel (data) / enums (labels). Paths derive from the project location, never `D:\...`.
- **Verification run scope:** run the smallest relevant test; to verify a fix re-run only the failed scenarios; do not follow with a full-suite run unless asked.
- **Unit tests:** run with `-Denv=clone-staging`.
- **Honesty:** never claim a test passed unless it was executed; say "compiled, not run live" when that is the case.

## 3. Environment gotchas (this machine)
Browser/analysis tools (chrome-devtools, browser-use, Lighthouse planned; axe DevTools, mitmproxy under evaluation): [MCP_TOOLING_GUIDE](MCP_TOOLING_GUIDE.md).

- `mvn`/`JAVA_HOME` are not on PATH: use `.\mvnw.cmd` (downloads Maven 3.9.9) or IntelliJ's bundled Maven with JDK 17.
- Local runs need `-Drunmode=local` (shipped `browser.properties` says `remote`).
- Launch long test JVMs outside the agent's process tree (WMI) because `runInParallel` pools hold users if the parent dies.
- If `HttpClient` fails with "Unable to establish loopback connection", the AF_UNIX temp dir fix is `-Djdk.net.unixdomain.tmpdir=${project.build.directory}` (already in `test.jvm.args`).

## 4. Completion report contract
1. Files changed/created (paths).
2. Validation performed (exact command + outcome) and what was *not* run.
3. Known limitations / `TODO(verify)` items.
4. Docs updated (or why none needed).

## Source of Truth
`../../AGENTS.md`, `../execution/TEST_EXECUTION_GUIDE.md`, memory feedback notes (no threshold masking, diagnostics not timeouts, re-run failed only, unit tests in clone-staging).

## Status
Verified (process document).

## Last Reviewed
2026-11-19

## Known Gaps
Linked docs under `../ui`, `../api`, `../data`, `../execution`, `../domain`, `../modules`, `../examples` are written by separate tasks; confirm they exist before relying on a link.
