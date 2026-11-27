# Test Quality Guardrails (read before writing any new test, flow, validator or data source)

Born from the 2026-11-24 Vendor Create review ([VENDOR_CREATE_REVIEW_FINDINGS.md](../review/VENDOR_CREATE_REVIEW_FINDINGS.md)): code that compiled and *looked* like the voucher style but could not fail, did not exercise its own data, and bypassed layering. Every rule is checkable by reading the diff. The `VR-nn` tag points to the motivating finding.

## A. A test must be able to fail
- **G1 — PASS needs an assertion.** Every `ReportLogger.pass(...)` / green tick must sit directly behind a check that can throw. Never log PASS inside a `catch`, never `return true` as a constant, never set a `*Verified(true)` flag for a check that was not executed. (VR-01, VR-02, VR-03)
  - Bad: `try { clickOk(); } catch (Exception ignored) {} ReportLogger.pass("Expected validation error confirmed");`
  - Good: read the popup text, `assertThat(text).contains(expectedMessage)`, then log PASS.
- **G2 — No `catch (Exception ignored)` / `catch (Throwable)`.** Catch the narrowest type (`NoSuchElementException`, `TimeoutException`), log it, and rethrow or record it in the soft-assert context. The only blanket-skip allowed is `IllegalStateException` from data gathering -> `SkipException` with the reason. (VR-09, VR-13)
- **G3 — Negative scenarios assert message + no side effect.** Store the exact `expectedMessage` in a message enum on the scenario (voucher reference `NegativeValidation`; [ENUM_AND_LABEL_STANDARDS](../ui/ENUM_AND_LABEL_STANDARDS.md) "Expected UI messages"); assert popup text/field error, then assert nothing persisted (or exactly the pre-existing row for duplicate-ID). `isNegative()` is a method on the scenario enum; never infer it from `testcaseid.contains("NEG")` or report wording. (VR-01, VR-03, VR-12)
- **G4 — Verify the Save outcome, not the click.** After Save, observe the result (window closed + list row, or success message) and treat an error popup as a failure with its text. Never auto-confirm "Yes/Discard" on a positive flow. (VR-02)
- **G5 — Compare against expected-from-data.** In DB validation a null column is a failure when the data supplied a value; do not guard comparisons with `actual != null`. Only claim a Level N if Level N queries ran. (VR-03)
- **G6 — Mutation check before "done".** Break the path once (wrong expected message, pre-existing ID, blank mandatory field) and show the test FAILS. A test never seen failing is unproven.

## B. Data must be real and fully used
- **G7 — Every data-model field is consumed.** Each field of the Merged DTO/Row has a fill step (or an assertion) or is deleted. Add a reflection unit test that fails when a loaded field has no consumer. Do not hard-code values the data model already carries (`"Company"`, `setPanDetails(true, ...)`). (VR-04)
- **G8 — One scenario = one distinct behaviour.** Two enum constants with identical template and steps are one scenario. A scenario named after a UI behaviour (shipping-copy, email format) must contain the step that exercises it. (VR-04)
- **G9 — Source selection by scenario/test method.** Excel/DB/API sources filter rows by test method (tag/column) and assign the `ScenarioType`; the test must not "default" a missing scenario. `testdata.source` is only how data is gathered — it never changes run mode, and API mode must never call the DB supplier or fall back silently to another source. Unbuilt = throw `UnsupportedOperationException`. (VR-05, VR-06; [Decision 5](../ai/DECISION_LOG.md))
- **G10 — No invented defaults.** DB/API lookups return real masters or throw `IllegalStateException("No active <master> for <screen>")` -> Skip with reason. No `.orElse("Sundry Creditors")`, no continue-on-DB-error. Use `ext='N'` and the entity's class/type filter; use `DataAvailabilityGuard`/`DataClaims` for reserved rows. DTO getters must not default missing data ("Others", "Unregistered"); defaults belong in the Excel template or builder, visibly. (VR-08, VR-13)

## C. Layering and SOLID
- **G11 — SQL only in DAOs** (`com.gsl.database.dao.<domain>`), bound parameters, read-only; validators and data sources call DAOs. Reuse `FinSlDao`, `Aud2SnapshotDao` before adding queries. (VR-08)
- **G12 — Generic classes never know a concrete domain.** `*PredicateFactory`, `*SaveFlowSteps`, `*Window` bases take a `Domain` enum and delegate to a per-domain strategy/registry (`SubLedgerDomainFiller`, `SubLedgerUiSpecRegistry`). No `instanceof Merged<Domain>Data`, no domain literals ("Vendor Master Create"), no ternary whose branches return the same domain class. Adding a domain = adding a class, not editing a shared one (OCP). Extends [utility-layering.md](utility-layering.md). (VR-07)
- **G13 — Catch exception types for control flow only where unavoidable**; never use try/catch to choose between two data shapes (Excel multi-sheet vs legacy single-sheet). Detect the shape (sheet names) and branch. (VR-13)
- **G14 — No dead code.** Every new page component, flow, validator and data class must be referenced from the test path *in the same change*. Before finishing: `grep -rn "<NewClass>" src` must show a non-self production reference. Do not leave a parallel hierarchy "for later" — one locator source of truth. (VR-10)
- **G15 — No copy-paste across tests/domains.** Share the login/navigate/open-add/lazy-load template (`VoucherSaveFlowSteps`-style) and keep test classes to annotations + typed data. A fix that needs the same edit in more than one test class is a duplication bug ([no-duplication.md](no-duplication.md)). (VR-11)

- **G20 — A new/changed DB column is an explicit decision.** Hand-written validators must not rely on `SELECT *` or null-guards to "tolerate" new columns; add the DAO column, model field and an expected-from-data assertion. Snapshot-engine columns are classified (`mustChangeTo` / `ignore` / `mandatoryNotNull` / `knownIssue`) rather than left to the `MUST_NOT_CHANGE` fallback unnoticed. Never loosen a table default to silence a failure. Procedure: [DATABASE_GUIDELINES 8.4a](../data/DATABASE_GUIDELINES.md). (VR-03)

- **G21 — A remediation claim needs per-item evidence.** "Fixed" means: the diff, a test that fails without it (or a mutation check), and a run id for the scenario it affects, recorded *per item*. No blanket ticks, no pasted sentence on unrelated items, no "fully remediated" while scenarios, modes (Excel/DB/API) or environments (e.g. `db.available=no`) were not run. State what was and was not run. (VR-21)
- **G22 — Assert the exact enum message, never keyword lists.** Expected validation/error text is an enum constant holding the exact rendered string (mirror `fixture/finance/NegativeValidation`); the predicate asserts `contains`/`equals` on it, and an unreadable message is a failure. Keyword-OR matchers (`"ID"`, `"required"`, `"format"`) are forbidden: `"id"` matches "invalid". (VR-17, VR-15)
- **G23 — A fail-fast must not be swallowed by a broad fallback.** `catch (Throwable)` -> "fall back to Excel/another source" turns an intentional `UnsupportedOperationException`/`IllegalStateException` into a silent different run. Catch narrowly, or fall back only through an explicit, logged, configured switch. A catch around `orElseThrow` must not turn the exception back into "use defaults". (VR-16, VR-18)
- **G24 — Unit tests must be able to fail.** No tests whose only assertion is `assertNotNull` on something that cannot be null, `isEmpty()==false` on a constant list, or "does not throw" on a getter. For each remediation add the test that would have caught the defect: filtering by method, field consumption, skip-on-missing-master, matcher specificity, fail-fast not swallowed. (VR-14)
- **G25 — No silent data substitution in fill steps.** A blank value in the scenario data stays blank on screen. Do not replace it with a hard-coded default (`"Company"` TDS source, `"Others"` company type) to make a flow proceed; if the screen needs a value, the scenario data supplies it. Values the app presets are enum/baseline contracts ([ENUM_AND_LABEL_STANDARDS](../ui/ENUM_AND_LABEL_STANDARDS.md) "Fixed component values"). (VR-19)

## D. Reporting parity
- **G16 — Match the voucher report tree** ([VALIDATION_CHECKLIST](../ai/VALIDATION_CHECKLIST.md) 3a): Description, Data Gathering/Resolution, `StepExecutor` steps with stable names, `Capture blank-form UI state` in the test, validation soft steps, `finalizeAsserts`, Actual Results. Seed holders (`ActualResultsHolder`/master holder) without wrapping in `catch (Exception ignored)`. (VR-12)
- **G17 — Report text and logic are separate.** Do not mutate `testcasename`/descriptions on a template and then read them back to decide behaviour. (VR-03, VR-12)

## E. Style
- **G18** Imports, not inline fully-qualified names. Config through `FrameworkConfig`, not `System.getProperty`. Native Selenium/DOM, not `Ext.ComponentQuery` for state (read-only diagnostics need a justification comment). No positional `[n]` xpath unless proven. (VR-13)
- **G19** Unit tests (offline, `-Denv=clone-staging`) accompany each new data source, fixture factory and DTO with delegation getters: TestCaseID join, method filtering, null children, id uniqueness. (VR-14)

## Review gate (paste into the PR/close-out)
- [ ] Mutation check done and evidence attached (G6).
- [ ] No `catch (Exception ignored)`, no constant `return true`, no PASS log without assertion (G1, G2).
- [ ] Negative scenarios assert message and no persisted row (G3).
- [ ] Every DTO field consumed; each scenario has distinct behaviour (G7, G8).
- [ ] Data source filters by method; API mode never uses DB; no invented defaults (G9, G10).
- [ ] SQL only in DAOs (G11); no domain `instanceof`/literals in generic classes (G12).
- [ ] Zero-reference grep run for every new class (G14); no copy-pasted test body (G15).
- [ ] Any new/changed DB column handled per DATABASE_GUIDELINES 8.4a (G20).
- [ ] Remediation/"Fixed" claims have per-item diff + test + run evidence (G21); negative messages are exact enum text (G22); no broad fallback swallows a fail-fast (G23); new unit tests can fail (G24); no silent data substitution in fill steps (G25).
- [ ] Report tree matches vouchers; holders populated without swallowing (G16).

## Source of Truth
`docs/review/VENDOR_CREATE_REVIEW_FINDINGS.md`, `docs/conventions/utility-layering.md`, `docs/conventions/no-duplication.md`, `docs/ai/VALIDATION_CHECKLIST.md`, memory feedback notes (no threshold masking, diagnostics not timeouts, native UI over ExtJS injection, data source vs run mode).

## Status
Verified against the reviewed source (2026-11-24); rules are normative, not yet enforced by tooling (candidate: ArchUnit/grep gates for G12, G14).

## Last Reviewed
2026-11-24

## Known Gaps
No automated gate yet; enforcement is by review checklist.
