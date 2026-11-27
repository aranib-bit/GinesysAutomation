# Fake (Generated) Test Data: names, phones, identifiers, amounts

Any value a test needs that is **made up** (a new vendor name, a phone number, an address, a PAN, a reference) is generated through the framework's Faker utilities, planned per field, and recorded in the report. This guide says what exists, where generation may live, and how to add a new field in a generic way.

## 1. What exists today (read 2026-11-26)
| Piece | Class / key | Notes |
|---|---|---|
| Generic facade | `com.gsl.utils.Faker.FakerUtils` | `randomInt`, `randomInt(min,max)`, `randomDouble`, `randomAmountLessThan`, `randomElement`, `randomName`, `randomEmail`, `randomPhone`, `randomReference` (`REF-XXXX-9999`), `randomRemarks`. Domain-agnostic: shape only |
| Shared context | `FakerContext` | region, locales, optional seed; effective seed is logged either way |
| Config | `FakerConfig` + `config/faker.properties` | `testdata.faker.region` (INDIA / FOREIGN / MIXED), `testdata.faker.foreign.locales`, `testdata.faker.seed` (optional, makes a run reproducible) |
| Party generators | `com.gsl.utils.Faker.party`: `PartyDataFactory` (one generator per thread), `IndianPartyGenerator`, `ForeignPartyGenerator`, `MixedPartyGenerator`, `PartyProfile` (record), `Completeness` (MINIMAL / TYPICAL / FULL, `testdata.party.completeness`), `FieldLimits` (`fit(value, max)`), `IndianIdentifiers` (PAN, GSTIN, PIN, mobile, IFSC, bank account), `Emails`, `Abbreviations` | Covers the party domain only |
| Consumers | `PartyRequestFactory`, `PartyRequestMapper`, `VendorApiClient`, `CustomerApiClient`, `PartyBulkDataFile` (API/bulk), voucher templates (`FakerUtils.randomReference` in `ApVoucherTemplateLoader` and friends) | |
| Test | `FakerContextUnitTest` | |
Faker is not thread-safe and tests run with `parallel="methods"`: never share one `Faker` instance across threads (`PartyDataFactory.generator()` is per thread).

## 2. Rules
1. **Use the utilities.** Random text/number/identifier values come from `FakerUtils` or a domain generator in `utils.Faker.<domain>`. No `new Faker(...)`, no `java.util.Random`, no ad hoc string building of "names" in page objects, flow steps or tests.
2. **Generation never lives in a page object.** A page class receives a value and enters it. (Current violation: `ItemAddPricing` generates prices with `FakerUtils.randomInt(10,10000)` inside the UI page component; move generation to the data source/DTO.) Layering follows [utility-layering](../conventions/utility-layering.md): generic shapes in `utils.Faker`, domain composition in the domain generator, values carried by the DTO.
3. **Lookups are never faked.** Ledger, site, trade group, tax region, doc scheme, class and other master-driven values come from DB/API/Excel; only free-form and identifier fields are generated.
4. **Explicit, not silent.** A blank Excel cell must not turn into a random value by accident (VR-19, G25). Generation is requested explicitly (scenario flag, data-source policy such as `testdata.party.completeness`, or a documented generate marker) and the generated values are shown in the report (Test Data Resolution) and used as the **Expected** side of UI, DB and API validations.
5. **Valid and within limits.** Every generated value respects the field's format (PAN, GSTIN, IFSC, PIN, mobile via `IndianIdentifiers`) and its maximum length (`FieldLimits.fit`).
6. **Unique where the business needs it.** Names, aliases, PAN/GSTIN, document/reference numbers carry a run-unique component and, where a clash is plausible, are checked/retried against DB or API (proposed generic helper). A "duplicate" negative scenario creates the clash deliberately.
7. **Reproducible.** The effective seed is logged; a failed scenario is re-run with `-Dtestdata.faker.seed=<logged seed>`. No unseeded randomness in assertions.
8. **No secrets or real people.** Generated data must not look like real credentials or real customers.

## 3. Data-mode policy
| Mode | Fake data |
|---|---|
| EXCEL | Explicit values from the workbook, or an explicit "generate" instruction; never silently blank-to-random |
| DB | Generated for new records the scenario creates; existing records chosen from the DB are never altered by generation |
| API | Generated for create bodies (`PartyRequestFactory` pattern); lookups resolved through clients |
The same DTO carries the value in all three modes ([NEW_TEST_FROM_SCRATCH_GUIDE](../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) Step 6c).

## 4. Add a new generated field (generic recipe)
1. **Classify** the field: free text / number / date / identifier with a checksum or pattern / master lookup (lookup = not faked, stop).
2. **Declare it once** in a field catalogue (proposed enum `FakeField`, extending the idea of `FieldLimits`): shape, maximum length, format rule, uniqueness requirement, source of the limit (DB column length or UI maxlength, `TODO(verify)` per field), allowed regions.
3. **Add a generic generator** to `FakerUtils` (or an identifier helper) taking parameters (length, range, locale/region) instead of one method per screen field; the domain generator composes it (like `IndianPartyGenerator`), and `Completeness`-style levels decide optional fields.
4. **Unit-test it** (offline, `-Denv=clone-staging`): same seed gives the same value, length within the limit, format matches the regex, thread safety if state is held.
5. **Use it in the data source** (DTO field), not in the page; log the value and seed in Test Data Resolution.
6. **Record it** in the catalogue table below and in the module doc.

## 5. Field catalogue (seed; extend per module)
| Field | Generator today | Limit (`FieldLimits`) | Used by |
|---|---|---|---|
| Party name | `faker.company().name()` + `fit` | 100 | party create (API/bulk) |
| Abbreviation / alias | `Abbreviations.of(name)` | 25 | party create |
| Contact person | `faker.name().fullName()` | 100 | party create |
| Address, city, district, state | `faker.address()` | 500 / 100 / 100 / 100 | party create |
| PIN | `IndianIdentifiers.pin` | 12 | party create |
| Mobile / landline | `IndianIdentifiers.mobile` / random 7-digit | 50 | party create |
| E-mail, website | `Emails.of`, `Emails.website` | 100 / 100 | party create |
| PAN, GSTIN, IFSC, bank account | `IndianIdentifiers.*` | 100 / 15 / 100 / 100 | party create |
| Reference no | `FakerUtils.randomReference` | n/a | voucher templates |
| Amount below a limit | `FakerUtils.randomAmountLessThan` | n/a | voucher templates |
| Item prices (RSP/WSP/MRP/standard) | `FakerUtils.randomInt(10,10000)` | n/a | `ItemAddPricing` (**inside a page object, to be moved**) |
Needed next (proposed, not built): Customer/Channel/Employee-specific fields, voucher narrations, dates within the open accounting year (see `AccountingPeriodResolver`), item names/codes, UDF text, remarks of controlled length. The UI Vendor create currently takes its values from Excel/DB/API sources; whether it should also use `PartyProfile` is `TODO(verify)`.

## 6. Anti-patterns
Generating inside a page object; `new Faker()` or `Random` outside `utils.Faker`; hard-coded sample names ("Test Vendor 1"); random values without a length limit; faking a lookup id; unseeded flaky data in assertions; logging the generated value only on failure; one generator method per screen field instead of a generic parameterised one.

## Source of Truth
`com.gsl.utils.Faker.*`, `com.gsl.config.{FakerConfig,PartyDataConfig}`, `src/test/resources/config/faker.properties`, `FakerContextUnitTest`, `docs/conventions/utility-layering.md`.

## Status
Partially Verified: classes and keys read; the `FakeField` catalogue, generic unique-value helper and per-field limit sources are **proposed**, not implemented.

## Last Reviewed
2026-11-26

## Known Gaps
Generation exists only for the party domain; `ItemAddPricing` still generates in a page object; limits are hard-coded in `FieldLimits`, not tied to DB column lengths; no generic uniqueness check; Vendor UI data source does not yet use `PartyProfile` (`TODO(verify)`).
