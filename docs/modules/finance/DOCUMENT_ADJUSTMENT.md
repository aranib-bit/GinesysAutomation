# Document Adjustment

A shared mechanism (table `fintag`) used by AP and AR vouchers to set off a payment/receipt against pending documents. There are no standalone Document Adjustment tests.

## Concepts
- Pending documents come from view `v_pending_adj` (posted documents only, `finpost.release_status='P'`). AP uses `debit_credit='C'`, AR uses `'D'`.
- Adjustment methods: Select Document, FIFO set-off, Reference-Site-wise FIFO set-off.
- Amount mismatch popups: Update payment / Adjust more (`AdjustmentMismatchAction`, `AdjustmentFlowSteps.applyAdjustment`, `readPending`, `okAnsweringMismatch`).

## Classes
- UI: `SelectDocumentPopup`, `ReferenceSiteWiseFIFOPopup`, `AdjustmentEntry`, `AdjustmentPopups` enum.
- Flow: `DocumentAdjustmentFlow`, `AdjustmentFlowSteps`.
- API: `DocumentAdjustmentApiClient` - `untagAllAdjustments`, `fetchPendingDocuments(module, gl, sl, ou, date)`, `fetchReferenceSitePending`. Only the untag direction is captured; there is no create-and-tag call.
- Bulk: `DocumentAdjustmentBulk` (k6 untag).
- Query: `PendingAdjQuery`, `ReferenceSiteQuery`; registries `DocumentReservationRegistry`, `ReferenceSiteAmountRegistry` (compare-and-set per sub-ledger + reference site).
- DB validators: `FinTagValidator`, `FinTagApValidator`, `AdjustmentTotalsValidator`, `AdjAmtCascadeValidator`.

## Rules
- A tagged document cannot be reverted, deleted or unposted until untagged. One `POST /documentAdjustments` with empty `AdjustedDocuments` clears all tags (checks both `entcode1` and `entcode2`).
- Selection: `DocumentSelector.selectAtomic` over-fetches `subLedgerCount x overfetchMultiplier`, reserves, re-reads and drops stale ones; result needs `selectedSls.size() == docsBySlKey.size()`.
- Reference-site selection must keep `current + requested <= pending`.

## Known pitfalls
- Scroll end-of-list false positive in `SelectDocumentPopup` (re-confirmed no-progress check, `selectdoc.*` in `wait.properties`).
- Backfill creates the pending document in the opposite voucher type (AR shortfall via AP on account; AP shortfall via AR).
- Unposted/unapproved backfill vouchers do not appear in `v_pending_adj`.

## Source of Truth
Classes above; `docs/approval/session-changes-2026-11-03.md`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
No create-and-tag API; no dedicated tests.
