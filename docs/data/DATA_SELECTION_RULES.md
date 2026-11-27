# Data Selection Rules

Rules the existing DB/API data sources apply when picking records. Extend these rather than inventing parallel logic.

## 1. Rule table
| Rule | Selection condition | Validation | Failure behaviour |
|---|---|---|---|
| OU/site scope | `admou_code IN (<ouCodes>)`, `ReferenceSiteCode IN (<ownerSiteCodes>)` | applicable to current user's OU/site | candidate dropped |
| Extinct masters | `finsl.ext='N'` (`ExtinctPartyFilter`) | not extinct | dropped; `NEG_EXTINCT_VENDOR_NOT_OFFERED` covers the negative |
| Posted/unposted | `finpost.release_status` P / U (N); `rootview.documentStatus` P/U | Edit/Delete need Unposted; Revert needs Posted | Edit with Posted source unposts first; else reselect/backfill |
| Pending documents | `v_pending_adj` lists **posted** docs only; AP adjusts `debit_credit='C'`, AR `'D'` | direction matches voucher type | backfill creates the opposite voucher (see lifecycle doc) |
| Tagging | `fintag` rows (`entcode1`/`entcode2`) | tagged docs cannot be reverted/deleted | untag via `DocumentAdjustmentFlow`, or choose UNTAGGED row (`ApVoucherTag`, `ApVoucherTagState`) |
| TDS | vendor lookup `tdsApp=YES`, master `tdsapplicable=Yes`; `finsl.tds_app` | non-TDS advance must not pick a TDS vendor (fixed 2026-10-30) | reselect / `TdsVendorBackfillStrategy` |
| Ledger type (GV) | `fingl.slapp`, `fingl.costapp` → `GlLineType` 1/2/3; sub-ledgers from `finsl_gl`, sites from `fingl_site` / `finsl_gl_site` | DB authoritative; Excel `Expected GL Type` is a soft assertion | skip with visible reason |
| Doc scheme | `DocSchemeResolver`: reads `admlastdoc.lastno` vs `admdocscheme.width`; exhausted at `10^width − 1`; modes AUTO (manual='N', non-test, most remaining), MANUAL, EXHAUSTED (test-named preferred) | scheme has numbers left | `ExhaustedDocSchemeBackfill` (clone-staging only) |
| Accounting year | `AccountingPeriodResolver` mirrors `FinVchMainBaseValidator`: `!date.atStartOfDay().isBefore(dtfr) && !date.atStartOfDay().isAfter(dtto)`, inclusive, no timezone conversion | date inside open accounting period | closed-period candidates guarded; cross-year/future-date negatives |
| Cheque | cheque book leaf unused (voucher-held leaf counts as used); `backfill.chequebook.*` | no duplicate | backfill via `ChequeBookApiClient` |
| Reference site | `ReferenceSiteAmountRegistry.tryReserve`: `current + requested ≤ pending` per (SubLedger, Reference Site) | atomic compare-and-set | rejected, released in teardown |
| Reservation | `DocumentReservationRegistry` / `DataClaims` not held by another test or JVM | claim confirmed | stale dropped, retry/reselect |
| Approval | AP only; rules/hierarchy from live config | voucher posted after approval | `CONFIGURATION_ERROR` for rules on `ENTRY_SOURCE`, `CASH_BANK`, `REMARKS` |
| User | `UserPool` per `UserType` | not excluded, not leased | blocks until timeout |

## 2. Selection algorithm
`DocumentSelector.selectAtomic(SelectorRequest)`: over-fetch `subLedgerCount × overfetchMultiplier` candidates → reserve each (`filterAndReserve`/`filterAndReserveUpTo`) → re-read → drop stale (`dropStaleReservations`) → return `DocumentSelectionResult` where `selectedSls.size() == docsBySlKey.size()`.

## 3. Payment-related selection
Cash cannot be post-dated; Bank accepts future dates within the accounting year; NEFT/RTGS instrument date ≤ entry date; cheque may be post-dated. GV payment variants: Cheque, NEFT/RTGS, None, Cash.

## 4. Scenario tags
GV: `GeneralVoucherTag` (`gv.tag`, e.g. EXPENSE, ASSET, TYPE2_SITE_ONLY); AP: `apv.tag`; execution groups MANDATORY / REGRESSION_PHASE1..3 (`gv.group`, `gv.edit.group`, `apv.group`, `arv.group`).

### 4.1 How scenarios are selected
In DB mode the scenario enum constant is the test case (no Excel row). `*FixtureFactory.scenariosFor(method)` keeps constants for which `SHOULD_RUN.test(scenario, methodName)` is true (only `ArVoucherFixtureFactory` ends with `default -> true`, which runs unlisted ones everywhere; AP, GV and `VendorFixtureFactory` end with `default -> false`, which drops them; list methods explicitly either way). Execution groups (`GeneralVoucherExecutionGroup`, `ArVoucherExecutionGroup`, `ApVoucherExecutionGroup`; tiers MANDATORY / REGRESSION_PHASE1..3) then filter by `-D<x>.group`, and `CoverageCatalog` lists every scenario with its tier. Pattern details: [DESIGN_PATTERNS](../architecture/DESIGN_PATTERNS.md) section 13.

## Source of Truth
`com.gsl.database.DocumentSelector`, `DocumentReservationRegistry`, `ReferenceSiteAmountRegistry`, `reservation/DataClaims`, `DocSchemeResolver`, `AccountingPeriodResolver`, `ExtinctPartyFilter`, `ApVoucherTag*`, `GeneralVoucherTag`.

## Status
Partially Verified (rules from code/Javadoc reading; SQL not re-run).

## Last Reviewed
2026-11-20

## Known Gaps
- GV tier counts: the live logic is `GeneralVoucherCombinations.resolveExecutionGroup` (MANDATORY 7, PHASE1 12, PHASE2 46, PHASE3 63); the 9/10/46/63 Javadoc in `GeneralVoucherExecutionGroup` is stale. Authoritative statement: [GENERAL_VOUCHER.md](../modules/finance/GENERAL_VOUCHER.md) section 12.
- Tenant boundary: no tenant column in DB queries; multi-tenancy is API/env-level only.
