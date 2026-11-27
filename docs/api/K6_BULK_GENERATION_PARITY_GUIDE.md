# k6 Bulk-Generation Parity (every new API call needs its bulk path)

When a UI test or backfill needs more data than exists, the framework asks k6 to bulk-create it. If the k6 script for that business action does not exist, the run fails **at the moment the data is needed**, which is the worst time. So an API capability is not "done" until its k6 bulk scenario exists, or an explicit, documented "no bulk" decision says why none is needed.

## 1. How bulk generation is launched (read 2026-11-26)
`DataAvailabilityGuard` -> `DataSourceRouter` (small quantity: API one by one; quantity over `smallQuantityThreshold`: `K6BULK`) -> `K6ProcessBulkDataProvisioner.provisionAndWait(strategy.k6ScriptKey(), quantity)` -> `K6Scripts.resolve(key)`:
1. override `datafallback.k6.scriptPath.<key>`, else
2. the `SCENARIOS` map in `K6Scripts`, else
3. `performance/k6/scenarios/backfill/<key>.js`, then `scenarios/performance/<key>.js`.
A missing file throws `DataSetupException: [K6Scripts] k6 script for key '<key>' not found`. The child process gets `TARGET_DOCS` and `TENANT`; the scenario must print `K6_SUMMARY created=N failed=M` (parsed by `K6Result`/`DocSchemeFiller`). Java hands data to k6 through `performance/k6/data/generated` (`*BulkProvisioner`, `*BulkDataFile`) and users through `K6UsersExport`.

## 2. The contract between Java and k6
- **Java owns the API contract.** `K6ContractTest` renders `performance/k6/lib/generated/endpoints.generated.js` from `WebApiEndpoints` and the vendor/customer create templates (`data/templates/*.json`) and fails when the committed copies drift (`-Dk6.contract.write=true` regenerates). So a new endpoint reaches k6 as a **constant only**; no flow or scenario appears by itself, and only vendor/customer have body templates.
- k6 never hard-codes paths, credentials or tenant values; it reads the generated endpoints, tenant config under `performance/k6/erp/config` and the Java-exported users file.
- Backfill scenarios live in `scenarios/backfill/` (their result is a count of created records); performance scenarios in `scenarios/performance/` (thresholds). They share `flows/` and `lib/`, never each other's scenario files ([performance/README](../../performance/README.md)).

## 3. Delivery chain: do these together, in one change
For each new business action that the API layer or a backfill can create (voucher, master, adjustment, approval step ...):
| # | Deliverable | Where |
|---|---|---|
| 1 | Endpoint constant, POJOs, factory, client method (already required) | `WebApiEndpoints`, `com.gsl.api.*` |
| 2 | **Body template** rendered from the Java default request | add to `K6ContractTest.render()` -> `performance/k6/data/templates/<action>.json` |
| 3 | **k6 flow**: one reusable business action using generated endpoints, the template, `lib/auth`, `lib/http`, user pool | `performance/k6/flows/<action>.js` |
| 4 | **Backfill scenario**: `TARGET_DOCS`/VUs, tenant, per-iteration unique values, idempotent, prints `K6_SUMMARY created=N failed=M` | `performance/k6/scenarios/backfill/<key>.js` |
| 5 | **Strategy key** returns that `<key>`; a `*BulkProvisioner` hands any data file | `BackfillStrategy.k6ScriptKey()`, `com.gsl.api.bulk.*` |
| 6 | Guard test updated (section 5) | `src/test/java/com/tests/API/` |
| 7 | Performance scenario **only if** a load test is wanted | `scenarios/performance/` |
| 8 | Parity table row (section 4) and docs | this guide, [API_ENDPOINT_COVERAGE](../coverage/API_ENDPOINT_COVERAGE.md) |
**Explicit "no bulk" decision:** allowed when the quantity is always tiny (for example one record per missing combination), but it must be written in the strategy comment **and** in the parity table with the reason and the quantity bound; if the bound can be exceeded, the router will send it to `K6BULK` and fail.

## 4. Parity table (current state; read 2026-11-26)
| Business action | API client | Backfill strategy -> key | k6 backfill scenario | Status |
|---|---|---|---|---|
| General voucher | `GeneralVoucher*` clients | `GeneralVoucherApiBackfillStrategy`, `GeneralVoucherEditRevertBackfillStrategy` -> `generalVoucherEditRevertBackfi...` | `createGeneralVoucher.js` exists; no script for the Edit/Revert key | Partial; comment says quantity always 1, never routed to K6BULK |
| AP voucher tagged | `ApVoucherApiClient` | `ApVoucherTaggedBackfillStrategy` -> `apVoucherTaggedBackfill` | none | **Missing** |
| AP voucher untagged / revert-edit | `ApVoucherApiClient` | `ApVoucherUntaggedBackfillStrategy` -> `apVoucherRevertEditBackfill` | none | **Missing** |
| AP -> AR pending docs | `ApVoucher*`, `ArVoucher*` | `ApVoucherArBackfillStrategy`, `ArVoucherApBackfillStrategy` | none | No script by design (quantity small); not guaranteed |
| TDS vendor | `PartyMasterWebApiClient`, TDS clients | `TdsVendorBackfillStrategy` -> `tdsVendorBackfill` | none | **Missing** |
| Pending AP document (service invoice adhoc) | `ServiceInvoiceAdhocApiClient` | `PendingApDocumentBackfillStrategy` -> `serviceInvoiceAdhoc` | mapped to `performance/smoke.js` (one invoice per run), dedicated backfill "follows" | **Workaround** |
| Pending AR document (DC) | `DcApiClient` | `PendingArDocumentBackfillStrategy` -> `createDc` | `createDc.js` | OK |
| Ledger master | `LedgerApiClient` | `LedgerMasterBackfillStrategy` | none | No script by design (quantity 1) |
| Sub-ledger Others | `SubLedgerOthersApiClient` | `SubLedgerOthersBackfillStrategy` | none | No script by design (quantity 1) |
| Vendor / Customer create | `VendorApiClient`, `PartyMasterWebApiClient` | none | none (templates exist) | **Missing** (needed for API data mode, bulk masters) |
| Cheque book | `ChequeBook*` | via GV backfill | `createChequeBook.js` | OK |
| Doc scheme fill | `DocScheme*` | `ExhaustedDocSchemeBackfill` | `fillDocScheme.js` | OK |
| Item / GRC / DC / TransferOut | `Item*`, `Grc*`, `Dc*`, `TransferOut*` | inventory flows | `createItem.js`, `createGrc*.js`, `createDc*.js`, `createTransferOut*.js` | OK |
| AR voucher, document adjustment, approval | `ArVoucherApiClient`, `DocumentAdjustmentApiClient`, approval clients | partly via AP/AR strategies | none (`documentAdjustmentReads.js` is a read perf flow only) | **Missing** |
`TODO(verify)`: exact `k6ScriptKey()` values for the strategies whose key is a constant, and whether any of the "missing" scripts exist under another name or outside `performance/k6`.

## 5. Guard tests (proposed, not implemented)
1. **Key resolution test** (offline, `-Denv=clone-staging`): for every `BackfillStrategy` implementation, call `K6Scripts.resolve(k6ScriptKey())`; it fails unless the script exists or the strategy is registered as `NO_BULK(reason, maxQuantity)`. This turns "fails during a run" into "fails in CI".
2. **Contract test extension:** `K6ContractTest.render()` gains one template per new create body, so k6 and Java bodies cannot drift.
3. **Parity registry:** each `*ApiClient` create/post method is listed with a k6 flow or `NO_BULK(reason)`; a new client method without an entry fails the test.
4. **Smoke by hand** before relying on a script: `cd performance/k6; TENANT=<tenant> TARGET_DOCS=1 k6 run scenarios/backfill/<key>.js`; expect `K6_SUMMARY created=1 failed=0`, then `TARGET_DOCS=<small N>`, then the Java launch.

## 6. Planning rule for a new test
At the planning step ([NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 1 and Step 6e) list every record the test or its backfill can consume (master, voucher, adjustment, approval, user) and answer for each: **how many can be needed in one run, and what creates them in bulk?** If the answer is "API one by one" write the bound; if it can exceed `smallQuantityThreshold`, a k6 scenario is part of this change.

## 7. Failure modes to design out
Missing script (above); summary line absent (scenario crashed before printing); user-pool exhaustion or login collisions (`perf` users, `K6UsersExport`); doc scheme exhausted (`fillDocScheme`); WebAPI host differing from the UI host; tenant not configured in `erp/config`; k6 binary not installed on the agent (`K6Runner` should report `K6Status`, never pass silently); data file from Java stale or empty.

## Source of Truth
`com.gsl.api.bulk.{K6Scripts,K6ProcessBulkDataProvisioner,K6Runner,K6Result,*BulkProvisioner}`, `com.gsl.database.{BackfillStrategy,DataAvailabilityGuard}`, `com.gsl.database.finance.*BackfillStrategy`, `src/test/java/com/tests/API/K6ContractTest.java`, `performance/k6/{flows,scenarios,lib}`, `performance/README.md`.

## Status
Partially Verified (file listings, `K6Scripts` and strategy comments read; no k6 run, no scenario content read).

## Last Reviewed
2026-11-26

## Known Gaps
Guard tests not implemented; missing flows/scenarios listed in section 4 not written; per-environment live runs needed once scripts exist; which strategies can truly exceed the small-quantity threshold is unverified.
