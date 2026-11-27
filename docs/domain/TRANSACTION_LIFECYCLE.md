# Transaction Lifecycle (GV / AP / AR)

## State model
States come from `finpost.release_status` (`P` posted, `U` unposted, `N` other) and rootview `documentStatus` (`P`/`U`).

```mermaid
stateDiagram-v2
    [*] --> Unposted: Save (create)
    [*] --> Posted: Save + auto-release / approval complete
    Unposted --> Posted: Release
    Posted --> Unposted: Revert (unpost)
    Unposted --> Unposted: Edit
    Unposted --> Deleted: Delete
    Posted --> Unposted: Untag first if tagged (fintag)
```

## Transition table

| Transition | UI | API | Blocking conditions | Automation |
|---|---|---|---|---|
| Create | Yes (GV/AP/AR) | `POST /vouchers/{ap|ar|general}` | Doc scheme exhausted, closed period, mandatory fields | UI + API tests exist for all three |
| Edit | Yes | `PUT` (update*Voucher) | Must be Unposted; tagged docs need care; date disabled on AP edit | UI tests; API client methods exist, no `@Test` caller |
| Revert | Yes (Actions menu) | `POST /vouchers/{seg}/revert` | Tagged (`fintag`) vouchers must be untagged first | GV + AP UI, AP API. No AR revert test |
| Release | Yes | `POST /vouchers/{seg}/release` | Approval workflow may hold it | Only inside GV edit fixtures |
| Delete | Yes | `DELETE` | Must be Unposted (revert first) | GV/AP/AR UI; AP API |

## Rules
- Edit tests with a Posted source voucher unpost it first as a preparation step.
- Revert: business refusals for GV are HTTP 200 with the message in `result[].item3`; use the `*OrThrow` client variants.
- Tag detection looks at both sides (`entcode1`/`entcode2`); one `POST /documentAdjustments` with empty `AdjustedDocuments` clears every tag (`DocumentAdjustmentFlow`).
- `v_pending_adj` lists only posted documents, so a backfilled voucher must be posted (and approved when the workflow is on) before it can be adjusted against.

## Known pitfalls
- AR skips arose from AP vouchers stuck unposted because of approval workflow; the approval backfill wire-in addresses this (built 2026-11-03, not run live).
- Edit date must be in the accounting year of the voucher; cross-year and closed-period cases are negative scenarios.

## Source of Truth
`FinanceVoucherLookupClient`, `GeneralVoucherApiClient`, `DocumentAdjustmentFlow`, `VoucherReleaseStatus`, `WebApiEndpoints.Lifecycle`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
Approval-driven state changes not verified live. `N` status meaning not confirmed.
