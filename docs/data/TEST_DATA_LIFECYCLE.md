# Test Data Lifecycle

```mermaid
flowchart LR
    R[Requirement: scenario] --> S[Select: DocumentSelector.selectAtomic]
    S --> C[Reserve: DataClaims / DocumentReservationRegistry]
    C -->|shortfall SkipException| B[DataAvailabilityGuard.selectOrBackfill]
    B --> BS[DataSourceRouter: WEBAPI / PUBLICAPI / K6BULK]
    BS --> S
    C --> A[Assign to UserCredential + test]
    A --> E[Execute]
    E --> V[Validate]
    V --> X[Release: claims released in finally/@AfterMethod]
```

## 1. Selection and claims
- `DocumentReservationRegistry`: global `RESERVED` set + thread-local `THREAD_RESERVATIONS`; `filterAndReserve`, `filterAndReserveUpTo`, `dropStaleReservations`, `release`, `releaseCurrentThread`. Cross-JVM via `FileClaimStore` under `target/claims/<env>/` (`claims.crossprocess.enabled`, `claims.ttl.minutes`, `claims.dir`).
- `DataClaims` namespaces: `DOC, CHQ, REFSITE, VCH, MD, SCHEME`; `tryReserve`, `release`, `releaseCurrentThread`, `withClaim` (serialises check-then-create).
- `ReferenceSiteAmountRegistry`: atomic CAS per (SubLedger, Reference Site).
- Release in `finally`/`@AfterMethod` (e.g. `ApVoucherApiTest`, `ApVoucherLifecycleApiTest`).

## 2. Backfill
`DataAvailabilityGuard.selectOrBackfill` catches a shortfall `SkipException`, backfills, retries once. `DataSourceRouter.decide`: quantity above `datafallback.smallQuantityThreshold` (20) → K6BULK; else WEBAPI then PUBLICAPI per `datafallback.smallQty.preferredOrder`. Auth: `backfill.auth.mode` (see API architecture doc).

`BackfillStrategy` implementations (`com.gsl.database.finance`):
| Strategy | Creates / does |
|---|---|
| `ApVoucherArBackfillStrategy` | AR shortfall: AP voucher posted on-account (Customer Advance) → `v_pending_adj` `debit_credit='D'`; checks `finsl.tds_app`; approves via approval workflow when enabled |
| `ArVoucherApBackfillStrategy` | AP shortfall for non-Supplier classes: AR voucher → `'C'` |
| `PendingApDocumentBackfillStrategy` | Service Invoice Adhoc, `saveAndRelease=true` (only `release_status='P'` is listed) |
| `PendingArDocumentBackfillStrategy` | Item→GRC→DC chain; replaced for AR, retained in code |
| `ApVoucherTaggedBackfillStrategy`, `ApVoucherUntaggedBackfillStrategy` | AP Revert/Delete/Edit rows |
| `GeneralVoucherEditRevertBackfillStrategy` | claims a Posted row and reverts it through the UI |
| `GeneralVoucherApiBackfillStrategy` | **stub** — throws `UnsupportedOperationException` |
| `LedgerMasterBackfillStrategy`, `SubLedgerOthersBackfillStrategy`, `TdsVendorBackfillStrategy`, `PartyBackfill` | masters |
| `ExhaustedDocSchemeBackfill` | provisions test schemes (`AR AP Test`, `GV Test`; `docscheme.*`) and fills with k6; only `docscheme.provision.allowed.envs` (clone-staging) |

Approval workflow (`workflow/approval/ApprovalWorkflow`): AP only; UI save wiring (`UiApprovalStrategy`) not done; built + unit-tested, **not run live** (see `docs/approval/session-changes-2026-11-03.md`).

Every `BackfillStrategy.k6ScriptKey()` must resolve to a script under `performance/k6/scenarios/` (or be a documented no-bulk case); a missing script fails when bulk data is needed. Parity table: [K6_BULK_GENERATION_PARITY_GUIDE](../api/K6_BULK_GENERATION_PARITY_GUIDE.md).

## 3. Failure handling
| Event | Behaviour |
|---|---|
| Test fails | claims released in `finally`/`@AfterMethod`; created vouchers remain (no cleanup) |
| Data partially consumed | stale reservation dropped on next selection; documents stay in the DB |
| Parallel test wants same record | `tryReserve` false → other candidate or retry |
| Data exhausted | backfill once; still short → `SkipException` with reason (visible in report) |
| Cleanup fails | none performed by design; `target/claims/` TTL expires claims |
| Pool starved | `UserPoolAcquisitionTimeoutException` after 600 s |

## 4. Doc scheme exhaustion and accounting year
`DocSchemeResolver` (modes AUTO/MANUAL/EXHAUSTED), `DocSchemeSelection`, `DocSchemeVoucherCounter`; `AccountingPeriodResolver`/`AccountingPeriodCache` supply valid date ranges and closed-period guards (fixed a `LocalDate.now()` bug that caused "wrong accounting year" save failures).

## Source of Truth
`com.gsl.database.*`, `com.gsl.database.finance.*`, `com.gsl.database.reservation.*`, `com.gsl.workflow.approval.*`.

## Status
Partially Verified.

## Last Reviewed
2026-11-19

## Known Gaps
HAR provisioner and k6 filler for exhausted schemes pending; borrowed-token backfill path not yet exercised live (project notes); `DataSourceRouter` constants beyond the 20 threshold not re-checked.
