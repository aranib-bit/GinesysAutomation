# Automation Coverage Matrix

Real coverage as of 2026-11-19, derived from `@TestCaseId`/test classes. Legend: Yes = automated test exists; Part = partial; No = none; Fixture = used only as a prerequisite inside other tests; N/A = not applicable.

## Voucher operations
| Feature | Create | Edit | Delete | Release | Revert | API | DB validation |
|---|---|---|---|---|---|---|---|
| General Voucher | Yes (UI+API) | Yes (UI, 30 scenarios) | Yes (UI) | Fixture (API) | Yes (UI) | Create only | Yes (+snapshot/audit) |
| AP Voucher | Yes (UI+API) | Yes (UI) | Yes (UI+API) | No | Yes (UI+API) | Create, Revert, Delete | Yes |
| AR Voucher | Yes (UI+API) | Yes (UI) | Yes (UI) | No | **No test** | Create only | Yes |
| Document Adjustment | via AP/AR | via AP/AR | N/A | N/A | untag in flows | untag, pending reads | `FinTag*` validators |
| Approval workflow | backfill only | N/A | N/A | N/A | N/A | gateways | Posted-state check; not run live |

## Other areas
| Area | Status |
|---|---|
| UI contract validation (GV/AP/AR) | Yes (`*UiValidation`); built 2026-10-06, not all paths run live |
| List view verification | AP passing on staging; GV/AR + advanced filter pending |
| Grid column menu | Yes (`GridColumnMenuSmokeVerification`, proven end-to-end 20260831_100815) |
| Finance Setup (Account Group/Class) | Yes (lifecycle tests) |
| Procurement Setup (Vendor Master) | Yes (`CreateVendor`, UI+DB validation with EXCEL/DB/API data modes) |
| Inventory (Group, Item, Category) | Yes (UI, older style) |
| Procurement (Receipts/GRC) | Yes (UI, older style) |
| Item/GRC/DC/Transfer Out/Service Invoice API | Endpoint scenario tests in `com.tests.API` |
| PUBLICAPI | Auth only; no business endpoints; disabled in staging |
| POS | **Not present** (no module, no tests) |
| Mobile/WMS | Placeholder only |
| Performance (k6) | `performance/k6`, separate framework; `K6ContractTest` checks drift |

## Per-environment notes
`qaprod`: `db.available=no`, `testdata.source=API`; DB-mode profiles fail fast. GV Mandatory 28/28 passed there (2026-10-27) with API backfill.

## Doc/code inconsistencies to resolve
- GV tiers: `GeneralVoucherCombinations` (current: 7/12/46/63, Round 21) vs stale `GeneralVoucherExecutionGroup` Javadoc (9/10/46/63).
- `docs/conventions/api-schema-contract-phase0.md` section 8 claims AR/GV have no API run-mode tests; they do.
- Schema validation wired only for AP API tests.

## Source of Truth
[FINANCE_TEST_COVERAGE.md](../modules/finance/FINANCE_TEST_COVERAGE.md), [API_ENDPOINT_COVERAGE.md](API_ENDPOINT_COVERAGE.md), `CoverageCatalog`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
"Not run live" items from project notes (approval workflow, AP/AR API data mode, multi-row payment, UI validation common stage) need live confirmation.
