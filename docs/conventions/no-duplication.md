# No duplicated code across AP / AR / GV (and anywhere else)

**Rule:** code that differs only by a constant, a type or a domain name exists **once**, in a shared home, with a hook or a
parameter for the difference. Copy-paste between `AP*`, `AR*` and `GV*` classes is not accepted in review.

## Where the shared code lives
| Layer | Shared home | The difference becomes |
|---|---|---|
| UI page components | `pages/pagecomponent/Finance/Operations/Common/*Base` (e.g. `VoucherSubLedgerInformationBase`, `VoucherMainGridBase`, `VoucherListPageBase`) | an abstract hook (`gridItemId()`, `domain()`, ...) |
| UI add pages | `VoucherAddPageBase` | a spec factory / `beforeSave()` hook |
| API clients | `api/client` shared base (`ApiClient` helpers, `FinanceVoucherLookupClient`) | module name / path segment parameter |
| API-mode test data | `utils/dataprovider/source/finance/ApiVoucherSupport`, `GatheringLogBuilder`, `LazyLoaders` | a parameter (module, cash/bank type, label) |
| DB-mode test data | `database/query/*` (owner site, GL, employee), `ExecutionFilter`, `VoucherTemplateSupport` | a policy flag |
| Test steps | `flow/Finance/Operations/Common` (`VoucherTestSteps`, `VoucherApiPostChecks`, `VoucherSnapshotSteps`) | domain enum / ref |
| Enums / DTOs used by 2+ domains | one common type (e.g. `VoucherRevertOutcome`) | - |

## Before adding code
1. Search for an existing method that already does it (`grep` the verb: `fetchCashBank`, `pickDocScheme`, `rootview`, ...).
2. If one exists for another domain, **move it to the shared home and call it from both** - do not copy and edit.
3. If you must add something new that two domains will need, add it in the shared home from the start.

## Enforcement
`mvn -Pcpd verify` runs PMD's copy/paste detector (minimum 100 tokens) and writes `target/cpd.xml`. It is report-only until the
backlog from the 2026-10-28 consolidation is cleared, then the build fails on new duplicates. Reviewers check the report for any change
touching `Ap*`/`Ar*`/`General*` classes.

Related: `utility-layering.md` (generic mechanics vs domain logic), `api-pojo-standard.md` (how every API call is written; its guard test fails when a client breaks it).
