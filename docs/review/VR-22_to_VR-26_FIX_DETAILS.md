# VR-22 to VR-26 — Fix Details (implementation guide)

Companion to [VENDOR_CREATE_REVIEW_FINDINGS.md](VENDOR_CREATE_REVIEW_FINDINGS.md) section F. For each finding: exact scope (re-grepped 2026-11-25), target design, step-by-step changes, edge cases, tests, acceptance criteria. Rules this implements: [CODE_STYLE](../CODE_STYLE.md) 5.1, [TESTING](../TESTING.md) 4 and 6, [PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md) section 4, [test-quality-guardrails](../conventions/test-quality-guardrails.md) G2/G10/G13/G14/G25, [ENUM_AND_LABEL_STANDARDS](../ui/ENUM_AND_LABEL_STANDARDS.md).

Legend: code blocks are **sketches (proposed)**; selectors marked `TODO(verify)` must be confirmed against the live DOM with the locator-builder workflow ([LOCATOR_CREATION_GUIDE](../ui/LOCATOR_CREATION_GUIDE.md)) before use. Nothing here was implemented or run.

## 0. Order and dependencies
| Step | Items | Why this order |
|---|---|---|
| 1 | VR-22 + VR-23 together | both need the same new controls (`LabeledCombo`, tab select helper); introduce them with their first callers (G14) |
| 2 | VR-25 | small, independent (footer blur, inline script) |
| 3 | VR-26 | independent of UI work; touches data layer only |
| 4 | VR-24 | largest; needs the API stack; can run in parallel with 1-3 on its own branch |
Re-run only the affected scenarios after each step (`-Pvendor-create -Denv=clone-staging -Drunmode=local -Dvendor.scenario=<NAME>`), never a full run. Risk: steps 1-2 change how every Vendor form field is entered; run all 17 scenarios at least once (one at a time) before closing VR-22/23, because only 3 of 17 have a live pass today.

---

## VR-22 Native combo entry (replace ExtJS-first + native fallback)

### Scope (re-grepped)
| File (package `com.gsl.pages.pagecomponent.Common.subledger`) | `setCombo(` calls | ExtJS call | `Keys.ENTER` guess |
|---|---|---|---|
| `SubLedgerProcurementTab` | 5 | `setExtJsComboByLabel` (L~62) | L66 |
| `SubLedgerSalesTab` | 4 | yes | L56 |
| `finance/SubLedgerFinanceLedgersSubTab` | 3 | yes | L51 |
| `finance/SubLedgerFinanceStatutorySubTab` | 3 | yes | L136 |
| `finance/SubLedgerFinanceTdsSubTab` | 2 | yes | L65 |
| `general/SubLedgerClassPanel` | 7 | 2 calls | L156 |
| `general/SubLedgerGeneralInformationPanel` | 3 | yes | L61 |
| `general/SubLedgerBillingDetailsPanel` | direct `setExtJsComboByLabel("City", ...)` L90 | yes | L93 |
| `general/SubLedgerShippingDetailsPanel` | direct `setExtJsComboByLabel("City", ...)` L77 | yes | L80 |
Total 27 `setCombo` call sites, 9 classes, 9 ENTER guesses. `ExtJsUtils.setExtJsComboByLabel` (L235) itself stays for legacy callers (15 files, see CODE_STYLE 5.1); this change only removes the sub-ledger usages.

### Target design
New generic control (no domain types, accepts a container scope and label text only):
`com.gsl.pages.pagecomponent.Common.controls.LabeledCombo` (proposed; same package the page-component guide names).
```java
public final class LabeledCombo {
    private final String containerXpath;                 // e.g. SubLedgerFooterBase.WINDOW_CONTAINER (+ sub-tab scope)
    public LabeledCombo(String containerXpath) { ... }

    /** Native, user-like selection; throws on any mismatch. */
    public void select(String fieldLabel, String optionText) {
        By input = By.xpath(containerXpath + "//label[.//span[normalize-space()='" + fieldLabel + "'] or normalize-space()='" + fieldLabel + "']"
                          + "/following-sibling::div//input");                  // TODO(verify) per ExtJS version, reuse existing Loc forms
        SeleniumUtils.click(input, WaitType.CLICKABLE, fieldLabel, LogCategory.UI_ACTION);
        ActionUtils.clear(input);                        // or Keys.chord(CONTROL,"a") + DELETE, via existing ActionUtils
        ActionUtils.sendKeys(input, optionText);
        By option = By.xpath("//div[contains(@class,'x-boundlist') and not(contains(@class,'x-boundlist-hidden'))"
                           + " and not(contains(@style,'display: none'))]//li[normalize-space()='" + optionText + "' or @data-qtip='" + optionText + "']"); // TODO(verify)
        SeleniumUtils.click(option, WaitType.CLICKABLE, fieldLabel + " = " + optionText, LogCategory.UI_ACTION);
        WaitUtils.waitForMaskGone();                     // existing passive waits (loading mask, waitForExtJS)
        String shown = SeleniumUtils.getAttribute(input, "value");   // passive read
        if (!optionText.equalsIgnoreCase(shown.trim()))
            throw new IllegalStateException(fieldLabel + ": expected '" + optionText + "' but field shows '" + shown + "'");
    }
}
```
Rules baked in (CODE_STYLE 5.1): native click/keys only; bound-list option clicked; value read back; a missing option throws (`NoSuchElementException`/timeout wrapped with the label and the visible options from `PageStateDiagnostics`); **no ENTER guess, no ExtJS fallback, no blank-to-default substitution**. Paged/remote combos (City, Ledgers with many rows): use the existing `SeleniumUtils` paged-boundlist helper (see its Javadoc near L453) instead of typing only; type-ahead filter first, then click.

### Step-by-step change list
1. Add `LabeledCombo` + a unit test of its xpath builder (no browser). Introduce it with the first caller: convert `SubLedgerClassPanel` (7 calls, the biggest) in the same change.
2. In each of the 9 classes: delete the private `setCombo(By, String, String)` body, keep a thin delegate `combo.select(label, value)` (or call the control directly), drop the `try/catch`, the `Keys` and `DriverManager` imports. Keep the existing null/blank skip (`value == null || value.isBlank()` -> do nothing) **only** where "field not part of this scenario" is intended; a scenario that wants a blank must not select anything (G25), and a non-blank value that cannot be selected fails.
3. `SubLedgerBillingDetailsPanel` / `SubLedgerShippingDetailsPanel` City: same control (City is a paged remote combo; verify type-ahead then click).
4. Delete the 9 copies of `setCombo`; `setInput` (5 copies) is a separate cleanup (page-component guide `LabeledTextField`) - not part of this fix.
5. Update [PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md) section 2 "known weaknesses" and CODE_STYLE 5.1 "current violations" (remove the nine classes from the list).

### Edge cases to decide with the live DOM
- Combos that are read-only or disabled (e.g. Vendor "Price List Name" on the Sales tab): `select` must throw "field is disabled" rather than click; the UI spec records disabled-state expectations separately.
- Options with the same text in different lists; options whose rendered text differs from the data value (use the enum owning the label, ENUM_AND_LABEL_STANDARDS).
- Handler-driven fields (TDS applicability, GST category): after selecting, assert the dependent field changed (TESTING 6 point 6) in the scenario, not in the control.

### Tests / evidence
- Unit: `LabeledComboXpathUnitTest` (label escaping incl. quotes/`&`, container scoping), `NoExtJsFallbackGrepTest` (grep gate: pattern `Ext\.ComponentQuery|setExtJsCombo|setGridCellValue|startEdit|WindowManager` returns nothing under `pagecomponent/Common/subledger/**` and `flow/master/**`).
- Mutation: rename an option in the data -> the step fails naming the field and option (not a later DB failure).
- Live: one scenario per tab (Class/General Info, Procurement, Sales, Ledgers, Statutory, TDS, Billing City) with the action trail showing click, type, option click, value read-back.

### Done when
- [ ] No `setExtJsComboByLabel`, `Keys.ENTER`, `catch` around combo entry in `Common/subledger/**`.
- [ ] All 27 call sites use `LabeledCombo`; missing option fails with label + option + visible options.
- [ ] Grep gate test green; one live pass per tab; guide/CODE_STYLE violation lists updated.

---

## VR-23 Verify tab selection and field values

### Scope
Six `switchToTab()` methods (General L35, Procurement L27, Sales L26, Finance L35, Production L19, Udf L19) plus four sub-tab switchers (`SubLedgerFinance{Statutory,Ledgers,GeneralLedger,Tds}SubTab.switchToSubTab`, `SubLedgerBillingDetailsPanel`, `SubLedgerShippingDetailsPanel`). Each clicks the label span (`x-tab-inner`), waits for the mask and `waitForExtJS()`; none asserts activation (`x-tab-active` has 0 hits in the package). Accessors like `page.financeTab()` click as a side effect.

### Target design
`com.gsl.pages.pagecomponent.Common.controls.ExtJsTabs` (proposed, generic):
```java
public final class ExtJsTabs {
    /** Clicks the tab label natively and proves it is now the active tab. */
    public static void select(String containerXpath, String tabLabel) {
        By label = By.xpath(containerXpath + "//span[normalize-space()='" + tabLabel + "' and contains(@class,'x-tab-inner')]");
        SeleniumUtils.click(label, WaitType.CLICKABLE, "Tab: " + tabLabel, LogCategory.UI_ACTION);
        WaitUtils.waitForMaskGone();
        By active = By.xpath(containerXpath + "//span[normalize-space()='" + tabLabel + "' and contains(@class,'x-tab-inner')]"
                           + "/ancestor::*[contains(@class,'x-tab')][1][contains(@class,'x-tab-active')]");   // TODO(verify): which ancestor carries x-tab-active in this ExtJS version
        if (!SeleniumUtils.isElementPresent(active, 3))
            throw new IllegalStateException("Tab '" + tabLabel + "' did not become active");
    }
    /** Optional: assert one signature field of the tab is visible (passed by the caller). */
    public static void select(String containerXpath, String tabLabel, By signatureField) { select(containerXpath, tabLabel); require visible(signatureField); }
}
```
Tab labels move to an enum (`SubLedgerTab`, `FinanceSubTab` from the page-component guide section 5.1; per ENUM_AND_LABEL_STANDARDS: exact rendered text). Each tab class's `switchToTab()` becomes `ExtJsTabs.select(WINDOW_CONTAINER, SubLedgerTab.X.label(), SIGNATURE)`.

### Step-by-step change list
1. Capture the real DOM of an active vs inactive tab (the `x-tab-active` holder) and of a sub-tab (vertical strip) and fix the two selectors (`TODO(verify)` above).
2. Add `ExtJsTabs` with the first callers: `SubLedgerGeneralTab` and `SubLedgerFinanceTab`; then convert the other four tabs and the four finance/billing/shipping sub-tab switchers.
3. Make opening a tab explicit: keep `SubLedgerMasterWindow.generalTab()` etc. but rename the side-effecting accessor semantics in the page-component guide (explicit `detail.open(tab)` is the target; do that rename in a separate change).
4. Delete the six copy-pasted `switchToTab()` bodies (each ~5 lines of click + mask + waits) in favour of the helper.
5. Field verification (the other half of VR-23): `LabeledCombo` already reads back (VR-22). For text fields add the same read-back to the shared text control; until that exists, add a read-back in the five `setInput` copies only where a scenario asserts the value (PAN, GSTIN, mobile, pincode), and fail if different. For radios (`setExtJsRadio` / PAN Yes-No) assert `x-form-cb-checked` after the click.

### Tests / evidence
- Mutation: change a tab label in the enum -> failure message `Tab 'X' did not become active` at the "Fill ... Tab" step, not later.
- Unit: selector builder test. Live: one run of `POSITIVE_FULL_PROCUREMENT` showing, per tab, click action + `active` check lines in `ui-actions.log`.

### Done when
- [ ] One tab-select helper; no per-tab `switchToTab()` click code.
- [ ] Every tab/sub-tab switch asserts activation; mutation check recorded.
- [ ] PAN radio, PAN/GSTIN/mobile/pincode text and all combos are read back.

---

## VR-24 API data mode for Vendor (rule: all three modes mandatory)

### Scope
`ApiVendorDataSource` (throws `UnsupportedOperationException` from `load` and `loadFreshForScenario`); `SubLedgerLazyLoader.forVendorScenario` passes it as the API arm of `LazyLoaders.route`. Existing building blocks: `VendorApiClient`, `PartyMasterWebApiClient`, `WebApiEndpoints` `Party.VENDOR_CREATE/UPDATE/LIST/GET`, `VendorMasterCreateRequest` (POJO), `src/test/resources/har-samples/party/vendor-create-notds.json`, schema folder `src/test/resources/api-schemas`.

### Decision needed first (ask the owner)
**What does "API data mode" mean for a master-create UI test?** Per [NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c and the "data source vs run mode" rule, `testdata.source=API` only changes **how test data is gathered** (e.g. reference masters read through the API instead of SQL), not how the vendor is created. The UI test still creates the vendor through the form. Confirm this reading; if instead the intent is an API *create* test, that is a separate test class (`VendorCreateApiTest`, like `ApVoucherApiTest`) and VR-24 splits in two.

### Design (data-gathering reading)
1. `ApiVendorDataSource.load(method)` returns placeholders exactly like `DbVendorDataSource.load` (same `VendorFixtureFactory.scenariosFor(method)` and `VendorFixtureFactory.placeholder`), so the scenario/enum layer is identical across modes.
2. `ApiVendorDataSource.loadFreshForScenario(placeholder, method)`:
   - resolve reference masters through the API (`PartyMasterWebApiClient` list/lookups for class, tax region, trade group, purchase term, city, GLs - confirm which endpoints exist; masters without an endpoint are `TODO(verify)` and must fail with a clear `IllegalStateException`, never default);
   - build `SubLedgerLiveDbRefs`-equivalent (rename to a mode-neutral `SubLedgerRefs` in a later cleanup) and call `scenarioType.loadData(refs)`, same as the DB source;
   - record every call in the API Test Data Gathering node (existing `SchemaValidationLog`/`LazyLoaders.route` hooks).
3. `SubLedgerLazyLoader.forVendorScenario` already routes api/db separately: no change.
4. Remove the "not implemented" skip from the supplier path; API mode must produce rows, not skips. No fallback to Excel or DB (G23).
5. Follow [api-pojo-standard](../conventions/api-pojo-standard.md): POJOs for bodies, no raw JSONPath beyond the cap guarded by `ApiPojoStandardGuardTest`.

### If the owner chooses "explicit exemption" instead
Record a dated exemption in `docs/modules/master/` and a `DECISION_LOG` row (reason, owner, expiry), keep the fail-fast, and mark the Vendor tests `TestType`/selection so API-mode profiles do not select them (otherwise the run shows 2 skips forever).

### Tests / evidence
- Unit (offline): `ApiVendorDataSourceUnitTest` with a stubbed client: returns one placeholder per scenario for each method name; a missing master -> `IllegalStateException`; never touches Excel.
- Live: `-Dtestdata.source=API -Dvendor.scenario=POSITIVE_MANDATORY_ONLY` passes; the report shows the API gathering node with the calls; `-Dtestdata.source=DB` and `EXCEL` unchanged.

### Done when
- [ ] API mode yields rows and a passing run, or a recorded exemption exists and profiles exclude Vendor.
- [ ] No fallback paths; API calls visible in the report.

---

## VR-25 Remove JS focus trick and the inline ExtJS script

### Scope
1. `SubLedgerFooterBase.clickSave()` L33-36: `executeScript("... document.activeElement.blur()")` inside `try { } catch (Exception ignored) {}`.
2. `SubLedgerPredicateFactory.positiveCreateBehavior` L81-88 (inside the "UI Validation" step): inline `Ext.ComponentQuery` dump of all window fields wrapped in `catch (Exception ignored)`.
3. `ExtJsUtils.queryInvalidFields()` (L399) is itself an `Ext.ComponentQuery` read (passive: `isValid()`, `getActiveError()`) - allowed by CODE_STYLE 5.1 as observation, but prefer a DOM read.

### Fix
1. **Blur:** why it exists - ExtJS commits a text/combo value on blur, so the last field must lose focus before Save. Do it natively: click a neutral element inside the window (the window header text, `WINDOW_CONTAINER + "//div[contains(@class,'x-window-header')]"`) or send `Keys.TAB` to the focused element via `ActionUtils`; then wait for the mask. Remove the `try/catch`. Verify with a scenario whose last-entered field is a text field (e.g. Pincode) that the value is saved (Level 1 `bpin` check).
2. **Inline dump:** delete the script. If the "active window fields before save" log is still wanted, call a single helper (`ExtJsUtils.dumpWindowFields()` reading labels and `input` values from the DOM) or drop it - the per-tab fill steps and the UI validation stage already record entered values. No `catch (Exception ignored)`.
3. **queryInvalidFields:** optional follow-up - replace with DOM: invalid fields carry `x-form-invalid-field` on the input and an error element (`.x-form-error-msg` / QuickTip); read label + `data-errorqtip`. Keep the method signature so `SubLedgerPredicateFactory` is unchanged. Mark `TODO(verify)` the exact classes in the live DOM.

### Tests / evidence
- Grep gate (same test as VR-22) extended to `pages/**` footer and `fixture/master/**`: no `executeScript` with `Ext.` or `.blur()`.
- Live: `POSITIVE_FULL_PROCUREMENT` and `NEG_BLANK_ID` pass; negative still reads the invalid-field message.

### Done when
- [ ] No JS focus/blur and no inline `Ext.ComponentQuery` in footer/predicate; no ignored catches there.
- [ ] Last-field-before-Save value verified in DB (Level 1).

---

## VR-26 Invented defaults in `SubLedgerLiveDbRefs`

### Scope (read 2026-11-25)
`@Builder.Default` literals: `classCode "SUPPLIER"`, `className "SUPPLIER"`, `arApLedgerCode "1001"`, `arApLedgerName "SUNDRY CREDITORS"`, `address`, `city "KOLKATA"`, `state "WEST BENGAL"`, `pincode "700001"`, `taxRegion "Intrastate"`, `tradeGroup "GST Trade Group"`, `purchaseTerm "Immediate"`, `purchaseGlCode "2001"`, `purchaseGlName "PURCHASE ACCOUNT"`, `panNo "AABCB1234D"`, `gstinNo ""`, `gstCategory "Unregistered"`, `tdsSection "194Q"`, `tdsSource "Company"`, `siteCode "1"`.
`DbVendorDataSource.fetchLiveDbRefs` overrides only: className, arApLedgerName, taxRegion, tradeGroup, purchaseTerm, city, purchaseGlName, existingSlid (and now throws if a master is missing). **Never overridden, so always the literal:** address, state, pincode, panNo, gstinNo, gstCategory, tdsSection, tdsSource, siteCode, classCode, arApLedgerCode, purchaseGlCode.

### Classify each field (do this first, in a table in the PR)
| Kind | Fields | Treatment |
|---|---|---|
| **Resolved masters** (must exist in the environment) | className, arApLedgerName, taxRegion, tradeGroup, purchaseTerm, city, purchaseGlName, tdsSource, tdsSection, gstCategory (if it is a master list), siteCode | no default; resolved from DB (`DbVendorDataSource`) or API; `orElseThrow(IllegalStateException)` -> Skip with the missing-master name |
| **Test inputs** (the test decides) | address, pincode, panNo, gstinNo, contact, mobile | explicit named constants in the scenario template or Excel columns (G10: "values in Excel/config"); PAN/GSTIN must be a valid format generated or listed deliberately, not "AABCB1234D" hidden in a refs default; unique where the app requires uniqueness |
| **Dead/unused** | classCode, arApLedgerCode, purchaseGlCode, state (confirm with grep: not read by `VendorTemplateLoader`) | delete |

### Change list
1. Remove every `@Builder.Default` literal for the "resolved masters" kind; fields start `null`. Add a `requireResolved()` called at the end of `fetchLiveDbRefs` that throws `IllegalStateException("Vendor reference not resolved: <field>")` for any null required field.
2. Add resolution for the four never-resolved masters: GST category list, TDS source, TDS section, owner site/OU. Table/DAO names are `TODO(verify)` (use the DB MCP read-only or the existing `FinSlDao`/`AdmSite*Dao` family; keep DAOs read-only, SQL only in DAOs, G11). If a value is not a master but a fixed UI option (e.g. TDS source "Company"/"Party"), it is an **enum constant** (ENUM_AND_LABEL_STANDARDS "Fixed component values"), not a refs default.
3. Move test inputs into `VendorTemplateLoader` as named constants (`TEST_ADDRESS`, `TEST_PINCODE`) or into the `Vendor.xlsx` Header/General sheets; PAN/GSTIN via a small generator (`IndianTaxIdGenerator`, proposed) producing format-valid values, with the invalid forms used by `NEG_INVALID_PAN` / `NEG_INVALID_GSTIN` declared next to the scenarios.
4. Delete unused fields. Keep `dbGatheringLog` and `existingSlid`.
5. `VendorTemplateLoader` lines using `refs.getTdsSource()/getTdsSection()/getGstCategory()` keep working; scenarios that need a specific section (`POSITIVE_WITH_TDS_194Q`) assert that the environment has it (resolve by name; Skip if absent) instead of assuming `"194Q"`.
6. Update [DATABASE_GUIDELINES](../data/DATABASE_GUIDELINES.md) 8.5 with the new resolved-field list.

### Tests / evidence
- Unit: `SubLedgerLiveDbRefsUnitTest` - builder has no defaults for resolved fields (reflection: every resolved field null by default); `requireResolved()` names the first missing field.
- Mutation: remove the TDS section from a test DB (or point at an env without it) -> `POSITIVE_WITH_TDS_194Q` Skips naming `194Q`, instead of running with a literal.
- Live: the three already-passing scenarios still pass; the report's Test Data Resolution node lists every resolved value with its query.

### Done when
- [ ] No `@Builder.Default` literal remains for a resolved master; test inputs are named constants/Excel; dead fields deleted.
- [ ] Missing master -> Skip with name; `POSITIVE_WITH_TDS_194Q` no longer assumes 194Q.

---

## Source of Truth
`pages/pagecomponent/Common/subledger/**`, `utils/Selenium/ExtJsUtils.java` (L235 `setExtJsComboByLabel`, L399 `queryInvalidFields`), `utils/Selenium/SeleniumUtils.java` (paged boundlist helper), `utils/dataprovider/fixture/master/{SubLedgerLiveDbRefs,SubLedgerPredicateFactory,VendorTemplateLoader,SubLedgerLazyLoader}.java`, `utils/dataprovider/source/procurement/{Db,Api}VendorDataSource.java`, `api/client/VendorApiClient.java`, `docs/CODE_STYLE.md`, `docs/TESTING.md`.

## Status
Design only, derived from reading the code on 2026-11-25. Selectors marked `TODO(verify)`, API endpoint availability for masters, and the "what is API data mode" decision are unconfirmed. Nothing implemented or run.

## Last Reviewed
2026-11-25

## Known Gaps
Exact DOM of active tabs, bound-list items and error elements not captured; DAO/table names for GST category, TDS source/section and site masters not confirmed; effort estimates not made.
