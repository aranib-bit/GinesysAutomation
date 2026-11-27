# Scenario Naming and Coverage Levels (fixture enums, BiPredicate selection, role/profile)

How to name scenario enum constants (`*ScenarioType`) so a reader knows **what kind of test it is and how deep it goes** (UI mandatory, business mandatory, one tab, all fields, permission by role/profile) without opening the code. The grammar and metadata below are **proposed**; existing names are inventoried in section 1 and are not renamed by this guide.

## 1. Today (read 2026-11-26)
Scenario enums: `ArVoucherScenarioType`, `ApVoucherScenarioType`, `ApVoucherEditScenarioType`, `GeneralVoucherScenarioType`, masters `VendorScenarioType`, `CustomerScenarioType`, `ChannelScenarioType`, `SubLedger{,Other,Employee}ScenarioType`, API `*ApiScenarioType`. Selection is a `private static final BiPredicate<Scenario,String> SHOULD_RUN` in each `*FixtureFactory`, one `case` per test method. The recorded convention is only `POSITIVE_*`, `NEG_*`, `BOUND_*` ([naming-conventions](../conventions/naming-conventions.md)). The real constants are mixed:
| Enum | Examples | Problem |
|---|---|---|
| `ArVoucherScenarioType` | `DOC_NO_ADJUSTMENT`, `SELECT_DOCUMENT`, `FIFO_SETOFF`, `NEG_BLANK_CASHBANK`, `BOUND_AMOUNT_MIN_VALID` | positives have no kind prefix |
| `GeneralVoucherScenarioType` | `POSITIVE_COMBINATION`, `MIXED_TYPES`, `NEG_SITE_NOT_ALLOCATED` | `MIXED_TYPES` has no kind; "combination" does not say how deep |
| `ApVoucherScenarioType` | `ADVANCE_NO_TDS`, `DOC_FIFO`, `DOC_PARTIAL_ADJUST_MORE_REFSITE_FIFO`, `NEG_BLANK_CASHBANK_ADD_ROW_RECOVER`, `BLANK_REFERENCE_ALLOWED`, `DOC_AMOUNT_READ_ONLY` | 15+ `DOC_*` mix positive, negative and UI-state checks |
| `VendorScenarioType` | `POSITIVE_MANDATORY_ONLY`, `POSITIVE_FULL_PROCUREMENT`, `POS_CASHDISC_ON_WITH_PCT_DAYS`, `INLINE_EMAIL_FORMAT`, `NEG_TDS_NO_SOURCE` | `POSITIVE_` and `POS_` both used; "mandatory" does not say UI or business |
Common gaps: no stated meaning of "mandatory" (UI red star vs business rule), no coverage-depth ladder, no role/profile dimension. The names are also `TestCaseId`, `CoverageCatalog`, report and Excel keys, so renaming has a blast radius (section 6).

## 2. Naming grammar (proposed)
`<KIND>_<COVERAGE>_<SUBJECT>[_<VARIANT>]`
| Part | Allowed values | Meaning |
|---|---|---|
| KIND | `POSITIVE`, `NEGATIVE`, `BOUNDARY`, `INLINE`, `PERMISSION` | save succeeds / save refused / limit values / field-level message while typing / role-profile entitlement |
| COVERAGE | `UI_MANDATORY`, `BUSINESS_MANDATORY`, `UI_AND_BUSINESS_MANDATORY`, `TAB_FULL_<TAB>`, `ALL_FIELDS` | see section 3 |
| SUBJECT / VARIANT | the business situation: `TDS_194Q`, `GST_REGISTERED`, `DOC_FIFO`, `BLANK_NAME` | what differs from the plain case |
Write the kind in full (`POSITIVE`, `NEGATIVE`, `BOUNDARY`); new names do not use `POS_`, `NEG_`, `BOUND_`. Examples: `POSITIVE_UI_MANDATORY`, `POSITIVE_UI_AND_BUSINESS_MANDATORY`, `POSITIVE_TAB_FULL_PROCUREMENT`, `POSITIVE_ALL_FIELDS`, `NEGATIVE_UI_MANDATORY_BLANK_NAME`, `NEGATIVE_BUSINESS_MANDATORY_TDS_NO_SOURCE`, `BOUNDARY_ALL_FIELDS_MAX_LEN_NAME`.

## 3. Coverage levels (the ladder every master/voucher should have)
| Level | Fields filled | Decided by |
|---|---|---|
| `UI_MANDATORY` | only fields the UI marks required (red asterisk, blank-save message) | UI baseline / blank-form capture |
| `BUSINESS_MANDATORY` | fields a business rule requires that the UI does not mark (e.g. TDS source when TDS applicable, ledger for a class) | business rule / application behaviour |
| `UI_AND_BUSINESS_MANDATORY` | union of the two: the smallest save that should succeed | both |
| `TAB_FULL_<TAB>` | every field of one tab (`GENERAL`, `PROCUREMENT`, `SALES`, `FINANCE`, `PRODUCTION`, `UDF`, or a sub-tab) on top of the mandatory set | page-component catalogue ([PAGE_COMPONENT_OBJECT_GUIDE](../ui/PAGE_COMPONENT_OBJECT_GUIDE.md)) |
| `ALL_FIELDS` | every field on every tab | all of the above |
Rules: each master and voucher gets the whole ladder (so coverage is comparable across modules); a scenario states which level it is, not "full"/"basic"; fixed dropdowns follow the "untouched = UI default" rule ([DROPDOWN_OPTION_CONTRACT_GUIDE](../ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md) 3b). Which of today's scenarios is actually UI-only vs UI+business is `TODO(verify)` per scenario before renaming.

## 4. Do not encode everything in the name: scenario metadata (proposed)
Keep names readable and put the dimensions in data the framework can use. Proposed interface on every scenario enum:
```java
interface ScenarioMeta {
    Kind kind();                 // POSITIVE, NEGATIVE, BOUNDARY, INLINE, PERMISSION
    Coverage coverage();         // UI_MANDATORY ... ALL_FIELDS
    Set<String> tabs();          // tabs/sub-tabs exercised (labels from the tab enum)
    Entitlement entitlement();   // DEFAULT_USER, ROLE_RESTRICTED, PROFILE_FLAG_ON, PROFILE_FLAG_OFF, ACTION_DENIED
    String description();        // one sentence for the report
}
```
`SHOULD_RUN`, reporting and coverage use this metadata, never string matching on the constant name. Proposed filters: `-Dfw.kind=NEGATIVE`, `-Dfw.coverage=UI_MANDATORY` (next to the existing `fw.*` selection filters). The coverage workbook and report get Kind / Coverage / Tabs / Entitlement columns instead of parsing names.

## 5. Role and profile scenarios
Per [role-profile-aware-testing](../plans/role-profile-aware-testing.md) a user's role, profile and site allocation **change at run time** and are resolved from the application's API; expected rights also come from API responses. Therefore:
- Constant names **never contain a concrete role or profile name**; they name the **capability under test**: `PERMISSION_MENU_VISIBLE`, `PERMISSION_ACTION_DENIED_REVERT`, `PERMISSION_PROFILE_FLAG_ADJUST_MANDATORY_ON`.
- The scenario declares an `entitlement` variant (section 4); the actual user comes from the entitlement resolver / `UserPool`, not from the name or Excel.
- Test families (from the plan): menu visibility, action enabled/disabled, profile flags, API access denied. Role x coverage combinations are driven by the selection predicate and the resolver, not by multiplying constants.
- This dimension stays separate from data source, run mode and validation switches.

## 6. Proposed renames (examples; verify what each scenario really covers first)
| Today | Proposed | Note |
|---|---|---|
| Vendor `POSITIVE_MANDATORY_ONLY` | `POSITIVE_UI_AND_BUSINESS_MANDATORY` (or `POSITIVE_UI_MANDATORY`) | decide which it is |
| Vendor `POSITIVE_FULL_PROCUREMENT` | `POSITIVE_TAB_FULL_PROCUREMENT` | |
| Vendor `POS_CASHDISC_ON_WITH_PCT_DAYS` | `POSITIVE_BUSINESS_RULE_CASHDISC_ON_WITH_PCT_DAYS` | `POS_` retired |
| Vendor `NEG_BLANK_NAME` | `NEGATIVE_UI_MANDATORY_BLANK_NAME` | |
| Vendor `NEG_TDS_NO_SOURCE` | `NEGATIVE_BUSINESS_MANDATORY_TDS_NO_SOURCE` | |
| AR `DOC_NO_ADJUSTMENT` | `POSITIVE_DOC_NO_ADJUSTMENT` | add kind |
| GV `MIXED_TYPES` | `POSITIVE_ALL_FIELDS_MIXED_TYPES` (check) | add kind and level |
| AP `BLANK_REFERENCE_ALLOWED` | `POSITIVE_BLANK_REFERENCE_ALLOWED` | |
**Migration rules (no silent renames):**
1. New scenarios use the grammar immediately; existing names stay until a reviewed rename change.
2. A rename touches every consumer in one change: `*FixtureFactory` cases, template loaders, `CoverageCatalog` rows, `TestCaseId`/report/Excel keys, suites and `-D*.group` filters, Jenkins profiles, docs. Grep first; keep a deprecated alias if a key must survive.
3. **Description mapping:** the AR/AP description builders switch on constant names as strings (`ArVoucherDescriptionBuilder.buildNegativeDescription`); update them in the same change or the report silently loses the sentence ([TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE](../execution/TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md) 1.4).
4. Re-run only the affected scenarios afterwards ([TESTING](../TESTING.md)).
5. Guard test (proposed, offline): every scenario constant matches the grammar regex or is in an explicit legacy allowlist, so a new constant outside the grammar fails.

## 7. Selection (`SHOULD_RUN`) guidance
One `case` per test method; pick scenarios from metadata (`kind`, `coverage`, `tabs`, `entitlement`); no `name().contains(...)`; each negative scenario carries its expected message enum ([NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6b).

## 8. Anti-patterns
Concrete role/profile names in constants; "MANDATORY" without UI or BUSINESS; "FULL" without a tab scope; `POS_` and `POSITIVE_` side by side; coverage meaning hidden in a comment; renaming a constant without updating coverage/report keys; multiplying constants per role instead of using an entitlement variant.

## Source of Truth
`com.gsl.utils.dataprovider.fixture.finance.*ScenarioType`, `...fixture.master.*ScenarioType`, `com.gsl.api.fixture.*`, `*FixtureFactory` (`SHOULD_RUN`), `docs/conventions/naming-conventions.md`, `docs/plans/role-profile-aware-testing.md`.

## Status
Partially Verified: the inventory is read from the enums; the grammar, `ScenarioMeta`, filters, renames and guard test are **proposed**.

## Last Reviewed
2026-11-26

## Known Gaps
No metadata on scenario enums; coverage level of each existing scenario unverified; role/profile entitlement resolver not implemented (see the role/profile plan); no grammar guard test; `-Dfw.kind` / `-Dfw.coverage` filters do not exist.
