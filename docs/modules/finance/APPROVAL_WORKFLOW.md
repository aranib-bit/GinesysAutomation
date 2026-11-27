# Approval Workflow Framework

Built 2026-11-03 (phases 1-5), unit-tested, **not run live**: Status Needs Review. Existing detail: `docs/approval/session-changes-2026-11-03.md`.

## Why it exists
With the approval workflow enabled, saved AP vouchers stay unposted until approvers act, which made AR backfill documents invisible in `v_pending_adj` (AR skips). The framework approves them automatically during backfill.

## Layout (`com.gsl.approval`)
`model` (Rule, RuleSet, Hierarchy, Level, Path, Task, Status, `PostedState`), `service` (Eligibility, Rule, Hierarchy, Level, Assignment, `UserDirectory`, `ApprovalPoller`, `WaitConfigPoller`), `api` (gateways, `ApprovalApiCalls`), `auth`, `evaluator`, `executor`, `facts`, `validation`, `reporting`. Entry point `workflow/approval/ApprovalWorkflow` with `ApprovalWorkflows`, `ApprovalOrchestrator`, `ApprovalBackfillSupport`. Client `ApprovalApiClient`.

## Flow
1. After save, check entity enabled (`ApprovalAction/IsWorkflowEnabled`; only an explicit `false` skips).
2. Resolve rule from live rules plus document facts, load hierarchy, approve each level in order (inbox `GetPending`, `GetApprovalPath`, `Approve`).
3. Verify the voucher is posted.

## Rules
- Read-only against configuration. Rules evaluated in priority order as a flat AND; the default rule is the catch-all.
- Quorum `ALL` or `CUSTOM` (`quorumCount`). Approver login is the directory `abbre`. Logged-in approvers are reused through `LiveApiSessions` and `SessionTokens.findByUserId`.
- `ApApprovalVariable` (13): `OWNER_SITE`, `VOUCHER_NO`, `CASH_BANK`, `ON_ACCOUNT`, `VOUCHER_DATE`, `REFERENCE`, `PAYMENT_AMOUNT`, `CREATED_PERSON`, `CREATED_ON`, `TOTAL_AMOUNT`, `ENTRY_SOURCE`, `REMARKS`, `SUB_LEDGER`. Rules on `ENTRY_SOURCE`, `CASH_BANK` or `REMARKS` give CONFIGURATION_ERROR in backfill.
- Config: `approval.autoapprove.enabled`, `approval.page.size` (`ApiConfig`); staging `approval.autoapprove.enabled=yes`.

## Limits
AP entity (`AP`) only. UI save wiring and `UiApprovalStrategy` not done. Tests: six `Approval*UnitTest` classes plus `ApVoucherCreateRequestJsonUnitTest` in `src/test/java/com/tests/API/`.

## Source of Truth
`com.gsl.approval.*`, `WebApiEndpoints.Approval`, `ApiConfig`.

## Status
Needs Review (not run live)

## Last Reviewed
2026-11-19

## Known Gaps
Live run pending; AR/GV not covered.
