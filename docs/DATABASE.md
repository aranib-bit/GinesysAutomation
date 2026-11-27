# DATABASE - canonical entry

Thin entry doc. The detailed rules and recipes are in [data/DATABASE_GUIDELINES.md](data/DATABASE_GUIDELINES.md); this page states the principles and links the sections. Related: [ARCHITECTURE.md](ARCHITECTURE.md), [data/TEST_DATA_ARCHITECTURE.md](data/TEST_DATA_ARCHITECTURE.md).

## 1. Principles
1. **Read-only from the framework - by convention only.** No `INSERT/UPDATE/DELETE/@SqlUpdate` exists in the framework's DB layer and writes go through the UI or API. This is **not enforced**: `DatabaseManager` / `DataBaseConfig` set no read-only flag, so the DB account has whatever rights the database grants it (`TODO(verify)` on the real account). Treat any new write as a design decision, not a shortcut.
2. **JDBI3 + HikariCP** (`DatabaseManager`, pool settings in `config/databaseconfig.properties`); PostgreSQL is the live dialect, Oracle and SQL Server dialects exist (`database/query/*`, `DbDialect`).
3. **SQL lives only in DAOs / `database/query` helpers**, bound with `@Bind` / `bindList`, never string-concatenated (guardrail G11).
4. **`db.available` switch:** `db.available=no` (e.g. `qaprod`) makes `DatabaseManager` refuse DB access; validation then follows `validation.nodb.mode=API|SKIP`.
5. **Scoping:** queries filter by OU and site codes and exclude extinct sub-ledgers (`finsl.ext='N'`); multi-tenancy is an API concern (`api.tenant.active`), not a DB column.
6. **Environment sanity:** `ConfigValidator` checks the DB host against the expected host of the selected `TestEnvironment`.

## 2. Where things live
| Concern | Location |
|---|---|
| Connection and pool | `com.gsl.database.DatabaseManager`, `DataBaseConfig` |
| DAOs / models | `com.gsl.database.dao.{adm,finance,inventory,...}`, `com.gsl.model.*` |
| Dialect-sensitive queries | `com.gsl.database.query.*` |
| Reservations / claims | `DocumentReservationRegistry`, `DataClaims`, `FileClaimStore` ([data/TEST_DATA_LIFECYCLE.md](data/TEST_DATA_LIFECYCLE.md)) |
| Validators | `com.gsl.validation.db.{finance,master,procurement}`, snapshot engine `com.gsl.validation.snapshot` |
| Table inventory | [data/DATABASE_GUIDELINES.md](data/DATABASE_GUIDELINES.md) section 5; master `finsl` tables section 8.5 |

## 3. Validation standards (links)
- **Leveled validator recipe and per-level output** (banner, SQL block, data table, green summary box, deferral line, verdict): section 8.1.
- **Meaningful values in brackets** (names resolved through DAO/enum, fail-soft): section 8.1a.
- **`creation_dt` save-time check and `db.creation.tolerance`** (config, never a literal): section 8.1b.
- **Master (sub-ledger) validators and the per-level standard:** section 8.1c.
- **Switches and the no-DB fallback:** section 8.2. **How to add a DAO / validator:** section 8.3.
- **Snapshot diff for Edit/Delete/Revert and the `aud2_*` audit pass:** section 8.4; **adding or changing a column on a validated table (schema drift):** section 8.4a; audit procedure: [ai/AUDIT_CHECK_GUIDE.md](ai/AUDIT_CHECK_GUIDE.md).
- **Test data selection, claims, backfill:** [data/DATA_SELECTION_RULES.md](data/DATA_SELECTION_RULES.md), [data/TEST_DATA_LIFECYCLE.md](data/TEST_DATA_LIFECYCLE.md).
- **Quality rules for DB checks** (assert-backed steps, no swallowed exceptions, explicit decision for new columns): [conventions/test-quality-guardrails.md](conventions/test-quality-guardrails.md).

## 3a. Enum-coded columns (short DB values)
Dropdown values are usually saved as short codes. The enum for the list carries both the UI label and the code (`label()`, `dbCode()`, non-throwing `fromDbCode()`); DB validation asserts `column == expected.dbCode()`, shows label + code with the name in brackets (8.1a), and reports an unknown saved code. The enum also marks the UI default option: if the test leaves the dropdown untouched, the default's code is the expected saved value. Never hard-code UI-to-DB translations in a validator. See [ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md](ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md) section 3a.

## 4. Rules for agents
- Do not change schema or data from the framework; do not run write statements through any DB tool against shared environments without explicit authorization.
- Add or change a validated column deliberately (section 8.4a); never let a hand-written validator silently ignore a new column.
- Keep credentials out of config files and docs: the DB password comes from `Secrets` (`databasepassword`), not from committed properties.
- Never claim DB validation passed when `db.available=no`; say which replacement ran (API read-back or skip).

## Source of Truth
`com.gsl.database.*`, `com.gsl.config.DataBaseConfig`, `config/databaseconfig.properties`, `docs/data/DATABASE_GUIDELINES.md`.

## Status
Partially Verified (read-only convention and section anchors verified in the guidelines doc and earlier code reads; DB account rights not checked).

## Last Reviewed
2026-11-25

## Known Gaps
Read-only is not technically enforced; real DB account privileges are unknown (`TODO(verify)`). Table inventory is a read list from earlier exploration, not a schema export. Oracle / SQL Server paths are unexercised in the current environments.
