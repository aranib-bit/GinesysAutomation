# Central layered rules: layers, precedence and how to use them

What an Edit scenario may do - which document it may claim, which value it may choose, what the application is expected to answer - used to be
re-implemented in every data source, so each flow had its own (sometimes missing) copy of the business rules. It now lives in one place:
`com.gsl.rules.edit` (generic engine, no Finance types) and `com.gsl.rules.edit.finance` (the Finance voucher rules built on it).
Rules are layered: whole Ginesys, module, family of pages, page.

## 1. Concepts
| Term | Meaning | Class |
|---|---|---|
| Rule | one business statement with an id, a layer and the actions it answers | `EditRule<F,P>` |
| Facts | everything a rule may look at, for ONE document; immutable | `VoucherEditFacts` (Finance) |
| Proposal | what the scenario intends to change (e.g. a new date) | `EditProposal` |
| Action | what is asked: `CLAIM_FOR_EDIT`, `CHANGE_DATE`, `CHANGE_VOUCHER_NO`, `REVERT` | `EditAction` |
| Verdict | `ALLOWED`, `REJECTED` (the app rejects), `LOCKED` (field not editable) or `NOT_APPLICABLE`, with rule id, layer, a stable `code` (e.g. a `NegativeValidation` constant name) and the message | `Verdict` |
| Rule set | the effective rules of one page after layering | `EditRuleSet` |
| Page profile | which module and which families a page belongs to (data only) | `PageProfile` |

## 2. Layers and precedence
| Layer | Applies to | Examples |
|---|---|---|
| `GLOBAL` | every Ginesys page | accounting period open; date inside the document's accounting year |
| `MODULE` | one module | Finance: Cash/Bank, BRS, instrument date, bank integration |
| `FAMILY` | pages that behave alike - **it can span modules** | Voucher (AP, AR, GV, ...); later Party master = Vendor (Procurement), Customer and Channel (Sales) |
| `PAGE` | one page | AP Voucher: date locked on edit |

- **Precedence per rule id: PAGE > FAMILY > MODULE > GLOBAL.** A rule with the same id in a more specific layer replaces the less specific one.
- A family is not a sub-level of a module. A page declares its module AND its families (`PageProfile.of("AP Voucher", "Finance", "Voucher")`; a Vendor page would be `("Vendor", "Procurement", "PartyMaster")`). `VoucherEditRules.forPage` assembles GLOBAL + the module's rules + the rules of every family the page declares + the page's own rules into one flat list, and `EditRuleSet.compose(List)` layers them (precedence, override check).
- **A discrepancy is allowed but never silent.** Members of one family sometimes differ. The replacing rule must return an `overrideReason()`; composing fails fast with a clear message if it does not, or if the same id appears twice in one layer. `EditRuleSet.overrides()` lists every recorded discrepancy ("DATE_EDITABLE_ON_EDIT: FAMILY -> PAGE (AP Voucher date is disabled on edit ...)") for reports and docs.
- Among verdicts that block a request, the most specific layer wins (`firstBlock`): AP's page-level LOCKED beats any rejection from a lower layer.
- Two facts keep layers from fighting: a rule answers only the actions it declares, and a rule that has nothing to say returns `NOT_APPLICABLE` (e.g. the Cash future-date rule ignores a date outside the accounting year, because the year rule already rejects it).

## 3. How to use it
Get the page's rule set and the document's facts, then ask:
```java
EditRuleSet<VoucherEditFacts, EditProposal> rules = VoucherEditRules.forPage(VoucherDomain.GV);
VoucherEditFacts facts = VoucherEditFactsReader.read(jdbi, VoucherDomain.GV, header, periodCache, PeriodDomain.FINANCE);

// 1. May this voucher be picked at all? (period open, not bank-reconciled, ...)
Optional<Verdict> block = rules.firstBlock(EditAction.CLAIM_FOR_EDIT, facts, EditProposal.none());

// 2. Which new date can this voucher take? (empty = none: skip the candidate with a reason)
Optional<LocalDate> date = VoucherEditDateService.resolve(jdbi, header, facts, VoucherEditDateVariant.RANDOM_MID, PeriodDomain.FINANCE);

// 3. What will the application do with that date? (empty = accepted)
Optional<Verdict> expected = VoucherEditDateService.expected(rules, facts, date.get());   // expected.get().code() / message()
```
| Consumer | What it takes from the rules |
|---|---|
| Claim SQL (`DbGeneralVoucherEditDataSource`) | the SQL form of a rule: `EditRule.claimCriteria` / `EditRuleSet.claimCriteria(action)` exist and the BRS rule provides its fragment, but **no data source calls `claimCriteria` yet** - the three GV claim queries concatenate the shared constant `VoucherEditRules.BRS_NOT_DONE_SQL` (the rule's own fragment), so there is still one definition. Calling `claimCriteria` from the claim queries is open work |
| Acceptance filter (GV `acceptanceFilter`, AR claim loop, AP `ApVoucherTagStateClaimSupport.eligible`) | `firstBlock(CLAIM_FOR_EDIT ...)` and "a valid date exists" |
| Date selection (GV via `GeneralVoucherEditRowAssembler`, AR) | `VoucherEditDateService.resolve` - never before the voucher's instrument date, past-only for RANDOM_MID, in-year future for FUTURE_DATE; empty = skip (the old resolver silently fell back to a date in a possibly closed month) |
| Expected outcome (GV) | the assembler's `dateVerdict` callback maps the verdict `code` to the `NegativeValidation` the test asserts (cross-year, Cash post-dated) |
| UI expectation (AP Date locked) | the AP page rule; `ApVoucherUiSpec.dateStateOnEdit` mirrors it |
Rule: a data source or test never writes its own claim filter, date choice or expected rejection for these business rules - it asks the rule set.

## 4. How to extend it
**Add a rule to an existing layer** (e.g. a new Finance rule)
1. Add one `FinanceRule.of("RULE_ID", RuleLayer.MODULE, EnumSet.of(EditAction.CHANGE_DATE), (r, f, p) -> ...)` entry in the right list of `VoucherEditRules` (`globalRules`, `financeRules`, `voucherFamilyRules`, `pageRules`). Return `Verdict.allowed/rejected/locked/notApplicable(r, ...)`; use a `NegativeValidation` constant name as `code` when the app message already has one.
2. If it needs a new fact, add the field to `VoucherEditFacts` and fill it in `VoucherEditFactsReader.read` (read-only queries only; reuse `AccountingPeriodCache`).
3. If the rule can also be a claim-query filter, add `.withCriteria(...)` with an alias-`m` fragment and use it in the claim SQL instead of a copy.
4. Add unit tests in `com.tests.rules.EditRuleEngineUnitTest` (accept, reject, boundary, and the page it must NOT affect).

**Register a new page in an existing family**: extend `VoucherEditRules.profileOf` / `pageRules`; if the page differs from its family, add a page rule with the same id and `.overriding("reason")`.

**Add a new module or family** (e.g. Party master across Procurement and Sales)
1. Create `com.gsl.rules.edit.<area>` with its own facts/proposal types and a catalogue class like `VoucherEditRules` (`forPage(...)` composing GLOBAL + module + the families + page rules; reuse the generic engine unchanged).
2. Give each page its `PageProfile` (module + every family). Vendor, Customer and Channel share the `PartyMaster` family rules; a member that differs registers an override with its reason.
3. Wire the page's data source through `firstBlock`/`claimCriteria` exactly as in section 3.

**Tests that every change must keep green**: layering and override tests (page beats family beats module beats global, silent override rejected, duplicate id rejected), the date-rule tests, and the parity test that the engine reproduces the expectations the GV variants used to hard-code (cross-year, Cash future date, Bank future date).

## 5. Finance voucher catalogue (`VoucherEditRules`)
| Layer | Rule id | Action | Behaviour |
|---|---|---|---|
| GLOBAL | `PERIOD_OPEN` | claim | the voucher's own accounting year and finance month are open |
| GLOBAL | `DATE_IN_VOUCHER_ACCOUNTING_YEAR` | change date | a new date outside the voucher's accounting year is rejected (`GV_EDIT_DATE_CROSSES_ACCOUNTING_YEAR`) |
| MODULE Finance | `BRS_DONE_BLOCKS_REVERT_AND_DATE` | claim, revert, change date | any `finvchdet.brsdt` set: not claimable, revert blocked (`REVERT_BRS_ALREADY_DONE`); SQL form `BRS_NOT_DONE_SQL` |
| MODULE Finance | `CASH_NO_FUTURE_DATE` | change date | Cash ledger (`fingl.srctype='C'`): an in-year date after today is rejected in all cases (`GV_CASH_POST_DATED_NOT_ALLOWED`) |
| MODULE Finance | `BANK_FUTURE_DATE_WITHIN_YEAR` | change date | Bank ledger: a future date inside the year is accepted; profile hook `pdcAllowed` (not modelled yet = unrestricted) |
| MODULE Finance | `INSTRUMENT_DATE_NOT_AFTER_VOUCHER_DATE` | change date | the new voucher date must not be earlier than the stored cheque / NEFT / RTGS instrument date ("Instrument date cannot be greater than voucher date.") |
| MODULE Finance | `BANK_INTEGRATED_DATE_LOCKED` | change date | the voucher's Cash/Bank GL has bank integration active (`fingl.bank_intg_status/activated_on/deactivated_on`): date locked |
| FAMILY Voucher | `DATE_EDITABLE_ON_EDIT` | change date | the date is editable on a voucher family page |
| FAMILY Voucher | `VOUCHER_NO_READONLY_ON_EDIT` | change voucher no. | read-only once the voucher exists |
| PAGE AP | `DATE_EDITABLE_ON_EDIT` (override) | change date | AP's Date is disabled on edit (`FIN-AP-EDIT-DATE-DISABLED`); recorded override of the family rule |
GV and AR have no page rules (date editable). The business sources: [CASH_BANK](CASH_BANK.md), [ERP_BUSINESS_RULES](../../domain/ERP_BUSINESS_RULES.md), [GENERAL_VOUCHER](GENERAL_VOUCHER.md), [AP_VOUCHER](AP_VOUCHER.md).

### Where the three Edit data sources use it
| Source | Uses |
|---|---|
| `DbGeneralVoucherEditDataSource` | BRS SQL constant in all 3 claim queries; `acceptanceFilter`: a valid date must exist and the engine must accept it (cross-year and Cash-future variants keep their deliberate violation, `GeneralVoucherEditVariant.proposesRejectedDate`); the chosen date and the expected rejection come from the engine |
| `DbArVoucherEditDataSource` | claim loop: `CLAIM_FOR_EDIT` block (period, BRS) + a valid date; new date from `VoucherEditDateService` (skip with a reason if none) |
| `ApVoucherTagStateClaimSupport.eligible` / `DbApVoucherEditDataSource` | period-open and BRS guard on every AP claim (also Revert/Delete) and on the payment-info claim; AP never changes the date |

### What stays outside the engine
Concurrency (`DocumentReservationRegistry`, `claimedThisRun`, `DbIdQueue`), data availability / backfill (`DataAvailabilityGuard`), data synthesis (new amounts, cheque/NEFT numbers, GL and site picking, DTO building) and the snapshot change-sets (`VoucherEditChangeSets`). GV's data-shape eligibility (GL line type, shared-glcode sibling, site allocation, payment-mode first row) and AP's tag-state / advance-vs-document / payment-info claim shapes are still in their data sources; moving them onto a scenario `Requirements` value is the planned next phase.

## 6. Known gaps and open items
- Bank integration: the three `fingl` columns exist but are NULL on every row of clone-staging (probe 2026-11-27), so the status value that means "active" has never been observed. Any non-blank status inside the activation window is read as active; `BANK_INTEGRATED_DATE_LOCKED` is unit-tested only, not live-verified.
- Role/profile permission to post-date (`allowPdcEntry`, `docs/plans/role-profile-aware-testing.md`) is not modelled: `pdcAllowed` is null. BRS beyond the `brsdt` guard, journals and party-master rules are not written (the engine and `PageProfile` are generic).
- Defects seen while reading the three Edit data sources: AR queue key is `FinanceARVoucher.Edit` while docs/messages say `.Modify`; the `SuiteDataLoader` AR query has no ORDER BY or guards; the AP payment-info claim matches any line but reads line 0; AP Document branches in `resolveDetailLineAmountCandidate` are unreachable; `DocumentReservationRegistry`'s DOC namespace mixes vchcode and document numbers; AP `pendingOf` does not add back the captured tag's amount.

- AP Edit asserts no deferred UI-validation failures unless it is an attachment run: `EditApVoucher` calls `VoucherSaveFlowSteps.finalizeAsserts(ctx)` only when `ctx.attachment != null` (the committed class never called it). Consequence: the known application defect "Date is editable on an untagged AP voucher" (rule `DATE_EDITABLE_ON_EDIT` at PAGE AP says LOCKED) fails only in attachment-enabled runs and is silent in `-Papvoucher` (FIN-AP-EDIT-HEADER-01 passes with a white, editable Date). **Fixed 2026-11-27**: `EditApVoucher` now always calls `finalizeAsserts`. AP profile (`-Papvoucher`, headless, clone-staging) after the change: 14/15 pass; the one failure is FIN-AP-EDIT-HEADER-01 reporting the known defect (Date editable on an untagged voucher, expected DISABLED) - left as a defect on purpose. AR Edit still asserts only in attachment runs (not changed).

## Tests
`com.tests.rules.EditRuleEngineUnitTest` (no DB, no browser): layering, override rules, every date rule, SQL form, GV parity. Run with `-Denv=clone-staging`.

## Source of Truth
`com.gsl.rules.edit.*` (engine), `com.gsl.rules.edit.finance.VoucherEditRules` (catalogue), `VoucherEditFactsReader`, `VoucherEditDateService`.

## Status
Engine, Finance catalogue and GV / AR / AP wiring implemented. Unit tests green 2026-11-27: 26 = `EditRuleEngineUnitTest` 15 + `AttachmentFrameworkUnitTest` 8 + `ApVoucherEditRestoredAdjustmentUnitTest` 3 (`com.gsl.validation.snapshot.finance`). Live, headless, clone-staging 2026-11-27: GV Edit mandatory 10/10 pass; attachment suite 6/6 pass (GV Edit now claims a voucher whose instrument date allows the new header date). Regression of the flows whose claim logic changed (headless, clone-staging, 2026-11-27, after the rules were wired): AR Edit (`-Par-edit`) 2/2 pass; AP profile (`-Papvoucher`: Create, Edit, Revert, Delete, plus the attachment test) 15/15 pass. Bank integration (`BANK_INTEGRATED_DATE_LOCKED`) is unit-tested only.

## Last Reviewed
2026-11-27

## Known Gaps
See section 6.
