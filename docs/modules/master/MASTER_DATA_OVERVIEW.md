# Master Data Overview

Masters the automation reads, creates or backfills. The DB is read-only from the framework; masters are created through the API (or UI for Setup tests).

| Master | Tables | Read by | Created by |
|---|---|---|---|
| GL ledger | `fingl`, `fingl_site` | data sources, `AdmClsQuery` etc. | `LedgerApiClient` (srctype `G` only, never Cash/Bank), `LedgerMasterBackfillStrategy` |
| Sub-ledger | `finsl`, `finsl_gl`, `finsl_gl_site` | data sources | `SubLedgerOthersApiClient`, `SubLedgerOthersBackfillStrategy` |
| Vendor / customer | party tables, `finsl` | `VendorApiClient`, `CustomerApiClient` | `PartyMasterWebApiClient`, `PartyBackfill`, `PartyBulkProvisioner` |
| TDS | `fintdstype`, `fintds_exception`, TDS source/agency/section | `TdsNameQuery`, `TdsMasterApiClient` | `TdsMasterApiClient`, `TdsVendorBackfillStrategy` |
| Cheque book | `finchqmain`, `finchqdet` | `ChequeBookService` | `ChequeBookApiClient` |
| Doc scheme | `admdocscheme`, `admlastdoc` | `DocSchemeResolver` | `DocSchemeAdminApiClient`, `DocSchemeProvisioner`, `ExhaustedDocSchemeBackfill` |
| Account group / class | `fingrp`, `admcls` | Setup tests | UI (`AccountGroupLifecycle`, `AccountClassLifecycle`) |
| Organisation | `admsite`, `admsite_ou`, `admyear`, `admou_year`, `hrdemp_ou` | `AdmSiteQuery`, `AdmOuQuery`, `AdmCmpQuery` | not created |
| Users | `UsersList.xlsx` | `UserCredentialLoader` | manual |

Rules: backfill strategies (`com.gsl.database.finance`) create only what a shortfall needs; `ExhaustedDocSchemeBackfill` only on envs in `docscheme.provision.allowed.envs`. `ExtinctPartyFilter` removes extinct parties. See [LEDGER_AND_SUBLEDGER.md](LEDGER_AND_SUBLEDGER.md).

Sub-ledger masters (Vendor, Customer, Sub Ledger Other/Employee, Channel): see [SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md](SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md) (target design: scenario enum + BiPredicate, leveled DB validation, `StepExecutor` report tree) and [SUBLEDGER_REVIEW_AND_REVISED_PLAN.md](SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) (review and corrections). Worked example: [MASTER_CREATE_TEST_EXAMPLE.md](../../examples/MASTER_CREATE_TEST_EXAMPLE.md). UI validation of the master forms (required for every new master test; Planned, not implemented): [SUBLEDGER_UI_VALIDATION_PLAN.md](SUBLEDGER_UI_VALIDATION_PLAN.md).

## Source of Truth
`com.gsl.database.query`, `com.gsl.database.finance`, `com.gsl.api.client`.

## Status
Partially Verified

## Last Reviewed
2026-11-20

## Known Gaps
Item and inventory masters not covered; `PartyBulkProvisioner` name taken from exploration notes (TODO(verify)).
