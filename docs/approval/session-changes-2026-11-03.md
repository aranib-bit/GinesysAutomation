# Session changes — 2026-11-03 (approval workflow + AR document selector)

Nothing here is committed. Paths are relative to `SeleniumFramework3.141_NEW`.

## 1. Why
Run `20261102_163606` skipped FIN-AR-ADD-DOC-01/-05 (and later -02).
- **DOC-01/-05:** the AP backfill voucher stayed unposted (`finpost.release_status='U'`) because AP approval is enabled on staging. `v_pending_adj` only lists posted (`P`) documents.
- **DOC-02:** the AR document selector cut each sub-ledger to `documentCount` documents *before* reserving them, so the new backfilled document was cut away while the oldest were held by other threads.

## 2. Approval workflow framework (AP Voucher first; entity code `AP`)
Runtime only: reads approval configuration, never creates or changes it.

Flow: after save → entity enabled? (explicit `false` only) → resolve rule from live rules + document facts → load hierarchy → approve every level in order → verify posted.

| Area | Location |
|---|---|
| Endpoints (`Approval` group, `GlobalUser.LIST`) | `src/main/java/com/gsl/api/webapi/WebApiEndpoints.java` |
| Client | `api/webapi/client/ApprovalApiClient.java` |
| Request/response POJOs | `api/webapi/model/{request,response}/approval/` |
| Domain model, enums, results | `approval/model/` |
| Services (eligibility, rules, hierarchy, user directory, assignment, level loop, poller) | `approval/service/` |
| API gateways | `approval/api/` |
| Rule evaluation + per-entity variable enums (`ApApprovalVariable`, 13 vars) | `approval/evaluator/`, `approval/facts/` |
| Approver sessions (reuse live token, else login; KillUser only on 012) | `approval/auth/`, `api/core/LiveApiSessions.java`, `api/core/SessionTokens.java` (+`findByUserId`) |
| Execution seam (API now, UI later) | `approval/executor/` |
| Posted check, Extent reporting | `approval/validation/`, `approval/reporting/` |
| Public entry + factory + backfill support | `workflow/approval/` |
| Config | `config/ApiConfig.java` (`approval.autoapprove.enabled`, `approval.page.size`), `config/WaitConfig.java` (`approval.poll.timeout.seconds`) |
| Staging flag | `src/test/resources/env/staging/api.properties` (`approval.autoapprove.enabled=yes`) |

Key decisions
- Rule order: priority 1 first; flat AND; default rule is the catch-all; line-basis conditions match if any line matches.
- Roles: users of a role come from the paged user directory (`GetListOfGlobalAppEmpUsers`, all pages until `totalCount`).
- Login name: the directory's `abbre` (unique across the 91 staging users). `eno` is display only; it differs from the login for 40 users.
- Quorum: ALL = every approver; CUSTOM = `quorumCount` reached, then the next level.
- Layering guard: flows call only `ApprovalWorkflow.execute`; nothing outside `approval/api` / `approval/executor` uses `ApprovalApiClient`.

Wired into: `database/finance/ApVoucherArBackfillStrategy.java`, `ApVoucherUntaggedBackfillStrategy.java` (approve after create when enabled; throws `DataSetupException` unless approved and posted).

## 3. API save now submits for approval
`api/model/apvoucher/ApVoucherCreateRequest.java`: `@JsonProperty` pins `yCode`, `isReadOnlyInstance`, `isAutoReleaseApplied` (Lombok was dropping the `is` prefix). `ApVoucherCreateResponse.java`: `message` + `getSaveMessage()`. `service/ApVoucherService.java`: sets auto-release when the flag is yes.

## 4. AR document selector fix
- `database/DocumentSelector.java`: reads all pending documents (`Integer.MAX_VALUE`), reserves with `filterAndReserveUpTo(rawDocs, documentCount, subLedgerCount + 2)`, then re-reads and drops stale sub-ledgers.
- `database/DocumentReservationRegistry.java`: `dropStaleReservations` moved here (shared by AR and AP).
- `utils/dataprovider/source/finance/DbApVoucherDataSource.java`: `dropStaleReservations` now delegates.
- `utils/dataprovider/source/finance/DbArVoucherDataSource.java`: `-Darv.onlyIndexes=2,5` re-run selector (same idea as `gv.onlyIndexes`).

## 5. Tests
`src/test/java/com/tests/API/`: `ApprovalEligibilityUnitTest`, `ApprovalPolicyRetrievalUnitTest`, `ApprovalRuleResolutionUnitTest`, `ApprovalAssignmentAndSessionUnitTest`, `ApprovalWorkflowExecutionUnitTest`, `ApVoucherCreateRequestJsonUnitTest`, plus an AR selector case in `DbApDocumentReservationUnitTest`. HAR samples are in `src/test/resources/har-samples/approval/`.

Run with `-Denv=clone-staging`: 134 approval/AP tests passed earlier; the 7 reservation tests pass after the selector change.

## 6. Live results (staging, headless)
- Approval: rule matched the same one the app uses, approver login resolved, approve succeeded, voucher POSTED.
- FIN-AR-ADD-DOC-02: passes (took VP/02682/26-27, saved AR/00141/26-27, DB levels 2/3/4a passed).

## 7. Not done / not verified
- DOC-01/-03/-05 not re-run since the login change to `abbre`.
- UI save flow wire-in (`VoucherSaveFlowSteps`) and `UiApprovalStrategy`.
- PO/PSO/SO/POI variable enums; rejection and resubmit.
- Unconfirmed operator assumptions: LIKE = case-insensitive contains, text EQ case-insensitive, BETWEEN inclusive.
- Backfill facts cover amount, site, creator, date, voucher no, sub-ledger; rules on ENTRY_SOURCE / CASH_BANK / REMARKS report CONFIGURATION_ERROR.
- Other callers of `DocumentSelector` not checked for the effect of reserving fewer documents.

## 8. Related files outside this list
- Plan: `C:\Users\arani.barman\.claude\plans\d-ginesysautomation-staging-reports-run-dazzling-dawn.md`
- Memory: `project_approval_workflow.md` (index line in `MEMORY.md`)
- Full transcript: `C:\Users\arani.barman\.claude\projects\D--SeleniumAutomationTesting-IdeaProjects-SeleniumFramework3-141-NEW\a63b5b6d-11d1-4669-955b-d17423c3bff4.jsonl`
