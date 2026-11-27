# Finance Module Overview

## Automated scope
| Area | Where | UI | API |
|---|---|---|---|
| General Voucher (GV) | `FinanceGenVoucher` | Create, Edit, Revert, Delete, UI validation | Create (WEBAPI) |
| AP Voucher | `FinanceAPVoucher` | Create, Edit, Revert, Delete, UI validation | Create, Revert, Delete |
| AR Voucher | `FinanceARVoucher` | Create, Edit, Delete, UI validation | Create |
| Document Adjustment | shared mechanism (`fintag`) | via AP/AR flows | untag, pending lookups |
| Approval workflow | AP entity only | not wired to UI save | API gateways + backfill |
| Finance Setup | Account Group, Account Class | lifecycle tests | none |
| List views | GV/AP/AR | `ListViewVerification`, `GridColumnMenuSmokeVerification` | none |
| Cash/Bank | counter-leg of each voucher | payment popup | `cashBankGL` field |

POS: no automation (see [AUTOMATION_COVERAGE_MATRIX.md](../../coverage/AUTOMATION_COVERAGE_MATRIX.md)).

## Common building blocks
- Menu enums: `MainMenuType.OPERATIONS`, `OperationsMenuType.*`; navigation via `NavigationUtils.navigateToFinanceSideMenu(home, MainMenuType, OperationsMenuType, PageClass)`.
- UI bases: `VoucherListPageBase`, `VoucherMainGridBase`, `VoucherFooterBase`, `VoucherDocumentInformationBase`, `VoucherSubLedgerInformationBase`, `PaymentInformationPopup` (subclasses per domain).
- Flow steps: `VoucherSaveFlowSteps`, `VoucherEditFlowSteps`, `AdjustmentFlowSteps`, `PostSaveDialogHandler`.
- Validation: `VoucherUiValidationStage` (UI, baseline in `Finance/UiStyleBaseline.xlsx`), snapshot engine `com.gsl.validation.snapshot`, DB validators (`*DbValidator`), API checks.
- Data: `Merged*DataSupplier` (see [TEST_DATA_ARCHITECTURE.md](../../data/TEST_DATA_ARCHITECTURE.md)), backfill strategies in `com.gsl.database.finance`.
- Domain enum `VoucherDomain` parameterises shared bases per voucher type.

## Tiers and selection
Groups `MANDATORY`, `REGRESSION_PHASE1/2/3` via `gv.group`, `gv.edit.group`, `arv.group`, `apv.group`. Maven profiles in `pom.xml` (`gv-mandatory`, `ar-mandatory`, `ap-mandatory`, `*-regression-phaseN`, `*-ui`, `ar-api`, `gv-api`). See [TEST_EXECUTION_GUIDE.md](../../execution/TEST_EXECUTION_GUIDE.md).

## Module docs
[GENERAL_VOUCHER.md](GENERAL_VOUCHER.md), [AP_VOUCHER.md](AP_VOUCHER.md), [AR_VOUCHER.md](AR_VOUCHER.md), [CASH_BANK.md](CASH_BANK.md), [DOCUMENT_ADJUSTMENT.md](DOCUMENT_ADJUSTMENT.md), [APPROVAL_WORKFLOW.md](APPROVAL_WORKFLOW.md), [FINANCE_TEST_COVERAGE.md](FINANCE_TEST_COVERAGE.md).

## Known pitfalls (cross-voucher)
- Never call `HomePage.logoutFromApplication()` directly; use `SessionManager`. Direct calls leaked `UserPool` users and left a stale nav cache (AP/AR pool starvation fix).
- Save button locator must be scoped to the open Add/Edit window (`VoucherFooterBase`); an unscoped locator hit the wrong window (GV COMBO failure).
- ExtJS mask detection uses the topmost-element check (`WaitUtils.isGenuineMaskVisible`); a third `LoaderStillInProgress` recurrence means real slowness, not a detection bug.
- Open issue: `TimeoutException` on `pageheader-toolbar` after side-menu clicks (diagnostics added in `NavigationUtils.verifyAndRecordPage`, root cause open).
- Cold-start: page-load timeout must be applied before `get()`; otherwise a skipped test after 180 s.
- Docker-grid viewport is 1366x768 config-driven; local maximise diverged and broke popup clicks.

## Source of Truth
`src/main/java/com/gsl/pages/Finance`, `pages/pagecomponent/Finance`, `flow/Finance`, `utils/dataprovider`, `database/finance`, `src/test/java/com/tests/Finance`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
Setup module and list-view tests are only summarised here.
