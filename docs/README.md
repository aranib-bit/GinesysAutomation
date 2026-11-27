# Docs Index

Entry point for the knowledge base. Mandatory first read for agents: [../AGENTS.md](../AGENTS.md). Docs never override code; when they disagree, inspect the source and fix the doc.

## Core documents (read first)
| File | Purpose |
|---|---|
| [PRD.md](PRD.md) | Product requirements: purpose, users, scope, requirements, non-goals, success criteria |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Architecture overview, flows, decisions (links to `architecture/*`) |
| [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) | UI-automation design system, UI style baseline, report visual language, native-UI rule |
| [DATABASE.md](DATABASE.md) | Database entry doc (links to `data/DATABASE_GUIDELINES.md`) |
| [SECURITY.md](SECURITY.md) | Secrets, redaction, environment isolation, findings |
| [CODE_STYLE.md](CODE_STYLE.md) | Code conventions and guardrails |
| [TESTING.md](TESTING.md) | Testing strategy, running, tiers, definition of done |
| [../AGENTS.md](../AGENTS.md) | Mandatory agent rules and routing |

## ai/ - process for AI/engineering work
| File | Purpose |
|---|---|
| [ai/AI_TASK_WORKFLOW.md](ai/AI_TASK_WORKFLOW.md) | Step-by-step process every task follows |
| [ai/NEW_TEST_FROM_SCRATCH_GUIDE.md](ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) | Recipe for a new screen/test, incl. scenario enum, DB validation layer, report node tree |
| [ai/CHANGE_IMPACT_ANALYSIS.md](ai/CHANGE_IMPACT_ANALYSIS.md) | Impact trees and regression selection before a change |
| [ai/IMPLEMENTATION_CHECKLIST.md](ai/IMPLEMENTATION_CHECKLIST.md) | Tick-list before reporting a change complete |
| [ai/VALIDATION_CHECKLIST.md](ai/VALIDATION_CHECKLIST.md) | What to verify and how to report honestly |
| [ai/DECISION_LOG.md](ai/DECISION_LOG.md) | Decisions that change how code must be written |
| [ai/ACTUAL_RESULTS_GUIDE.md](ai/ACTUAL_RESULTS_GUIDE.md) | How to add the Actual Results report section for a new test (holder, renderer, DomainReporter) |
| [ai/AUDIT_CHECK_GUIDE.md](ai/AUDIT_CHECK_GUIDE.md) | How to add the audit (`aud2_*` / AuditLog) check for a new test, switches, cases A-D |
| [ai/EXTEND_EXISTING_TEST_GUIDE.md](ai/EXTEND_EXISTING_TEST_GUIDE.md) | Adding audit / Actual Results / UI validation / a field to an existing feature or test without breaking it |
| [ai/AGENT_ROLES.md](ai/AGENT_ROLES.md) | Tool-neutral reusable agent prompts |

## architecture/
| File | Purpose |
|---|---|
| [architecture/FRAMEWORK_OVERVIEW.md](architecture/FRAMEWORK_OVERVIEW.md) | Entry overview of the framework |
| [architecture/PROJECT_STRUCTURE.md](architecture/PROJECT_STRUCTURE.md) | Real package/folder layout |
| [architecture/DESIGN_PATTERNS.md](architecture/DESIGN_PATTERNS.md) | Patterns in use, extension rules |
| [architecture/DEPENDENCY_MAP.md](architecture/DEPENDENCY_MAP.md) | Class/package relationships and flows |
| [architecture/ARCHITECTURAL_DECISIONS.md](architecture/ARCHITECTURAL_DECISIONS.md) | Rationale behind the decision log |
| [review/VENDOR_IMPLEMENTATION_CHANGE_REQUIREMENTS.md](review/VENDOR_IMPLEMENTATION_CHANGE_REQUIREMENTS.md) | Consolidated required changes in the Vendor implementation (work packages WP0-WP9) |
| [review/VR-22_to_VR-26_FIX_DETAILS.md](review/VR-22_to_VR-26_FIX_DETAILS.md) | Fix details for native combos, tab/field verification, API mode, JS tricks, invented defaults |
| [architecture/LAYER_SEGREGATION_PLAN.md](architecture/LAYER_SEGREGATION_PLAN.md) | Proposal (not implemented): 4-layer model, boundary violations, phased cleanup |

## ui/
| File | Purpose |
|---|---|
| [ui/UI_AUTOMATION_ARCHITECTURE.md](ui/UI_AUTOMATION_ARCHITECTURE.md) | How the Selenium layer is built |
| [ui/UI_COMPONENTS_GUIDE.md](ui/UI_COMPONENTS_GUIDE.md) | Inventory of reusable UI building blocks |
| [ui/LOCATOR_STANDARDS.md](ui/LOCATOR_STANDARDS.md) | What a locator may look like |
| [api/UI_DISCOVERED_API_WORKFLOW.md](api/UI_DISCOVERED_API_WORKFLOW.md) | UI once -> collect API calls -> codify -> run via API; browsing other masters for dependency lookups |
| [execution/TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md](execution/TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md) | How the report title/description is formed (Finance Voucher convention) and the Test Data box structure for large data |
| [data/SCENARIO_NAMING_AND_COVERAGE_GUIDE.md](data/SCENARIO_NAMING_AND_COVERAGE_GUIDE.md) | Self-explanatory scenario enum names: kind + coverage level (UI/business mandatory, tab full, all fields) + role/profile entitlement |
| [data/FAKE_DATA_GUIDE.md](data/FAKE_DATA_GUIDE.md) | Generated test data (names, phones, identifiers): existing Faker utilities, rules, generic recipe for new fields |
| [ai/MCP_TOOLING_GUIDE.md](ai/MCP_TOOLING_GUIDE.md) | chrome-devtools + browser-use for UI analysis, Lighthouse for failing tests; axe DevTools / mitmproxy under evaluation |
| [api/K6_BULK_GENERATION_PARITY_GUIDE.md](api/K6_BULK_GENERATION_PARITY_GUIDE.md) | Keeping k6 bulk-generation scenarios in step with every new API call; parity table and guard-test plan |
| [api/API_CONTRACT_DRIFT_GUIDE.md](api/API_CONTRACT_DRIFT_GUIDE.md) | Detecting and alerting new/missing/changed API request/response parameters |
| [ui/PAGE_COMPONENT_OBJECT_GUIDE.md](ui/PAGE_COMPONENT_OBJECT_GUIDE.md) | Page-component breakdown for tabbed forms (window, header, tabs, sections, fields), reuse and per-form flexibility |
| [ui/LOCATOR_CREATION_GUIDE.md](ui/LOCATOR_CREATION_GUIDE.md) | Screenshot to verified locator procedure |
| [ui/ENUM_AND_LABEL_STANDARDS.md](ui/ENUM_AND_LABEL_STANDARDS.md) | UI text lives in Java enums |
| [ui/CENTRAL_FIELD_UTILITY_PLAN.md](ui/CENTRAL_FIELD_UTILITY_PLAN.md) | Central parametrised field controls and application-wide fields (Owner Site, Cash/Bank, party picker ...), migration plan |
| [ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md](ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md) | Fixed dropdown values: enum (label + short DB code), live-list drift detection and notification plan |
| [ui/WAIT_AND_SYNCHRONIZATION.md](ui/WAIT_AND_SYNCHRONIZATION.md) | Wait rules and ExtJS mask handling |
| [ui/UI_VALIDATION_STANDARDS.md](ui/UI_VALIDATION_STANDARDS.md) | Common UI validation stage |
| [ui/UI_IMPLEMENTATION_EXAMPLES.md](ui/UI_IMPLEMENTATION_EXAMPLES.md) | Verified UI code excerpts |

## api/
| File | Purpose |
|---|---|
| [api/API_AUTOMATION_ARCHITECTURE.md](api/API_AUTOMATION_ARCHITECTURE.md) | API layer roles and structure |
| [api/API_CLIENT_STANDARDS.md](api/API_CLIENT_STANDARDS.md) | Client layering and POJO rules |
| [api/API_VALIDATION_STANDARDS.md](api/API_VALIDATION_STANDARDS.md) | API validation layers |
| [api/PAYLOAD_AND_SCHEMA_GUIDE.md](api/PAYLOAD_AND_SCHEMA_GUIDE.md) | Payload factories and schemas |
| [api/API_IMPLEMENTATION_EXAMPLES.md](api/API_IMPLEMENTATION_EXAMPLES.md) | API patterns |

## data/
| File | Purpose |
|---|---|
| [data/TEST_DATA_ARCHITECTURE.md](data/TEST_DATA_ARCHITECTURE.md) | Excel/DB/API data modes, suppliers, scenario enum data flow |
| [data/DATA_SELECTION_RULES.md](data/DATA_SELECTION_RULES.md) | How records are picked |
| [data/DATABASE_GUIDELINES.md](data/DATABASE_GUIDELINES.md) | Read-only DB rules, DAO and validator recipes |
| [data/TEST_DATA_LIFECYCLE.md](data/TEST_DATA_LIFECYCLE.md) | Claims, reservations, backfill lifecycle |

## execution/
| File | Purpose |
|---|---|
| [execution/TEST_EXECUTION_GUIDE.md](execution/TEST_EXECUTION_GUIDE.md) | Build, run, filter, debug |
| [execution/TESTNG_SUITE_GUIDE.md](execution/TESTNG_SUITE_GUIDE.md) | Suite files and parallelism |
| [execution/CONFIGURATION_AND_ENVIRONMENTS.md](execution/CONFIGURATION_AND_ENVIRONMENTS.md) | Config mechanism and environments |
| [execution/LOGGING_AND_REPORTING.md](execution/LOGGING_AND_REPORTING.md) | Logs, Extent report structure, step tree |
| [execution/JENKINS_PIPELINE_GUIDE.md](execution/JENKINS_PIPELINE_GUIDE.md) | Jenkinsfile behaviour |

## modules/
| File | Purpose |
|---|---|
| [modules/finance/FINANCE_MODULE_OVERVIEW.md](modules/finance/FINANCE_MODULE_OVERVIEW.md) | Finance automated scope |
| [modules/finance/GENERAL_VOUCHER.md](modules/finance/GENERAL_VOUCHER.md) | GV knowledge |
| [modules/finance/AP_VOUCHER.md](modules/finance/AP_VOUCHER.md) | AP voucher knowledge |
| [modules/finance/CLOUD_STORAGE_VALIDATION_GUIDE.md](modules/finance/CLOUD_STORAGE_VALIDATION_GUIDE.md) | Object-level proof of uploaded attachments in Azure Blob (size + SHA-256): switches, where the secret goes (IntelliJ and Jenkins), statuses, adding a provider |
| [modules/finance/ATTACHMENT_DOCUMENT_TYPES.md](modules/finance/ATTACHMENT_DOCUMENT_TYPES.md) | The 21 realistic attachment documents (PDF / PNG / JPG / DOCX): which type a test uploads, master-data use, every `attachment.*` setting, how to add a type |
| [modules/finance/ATTACHMENT_FRAMEWORK_GUIDE.md](modules/finance/ATTACHMENT_FRAMEWORK_GUIDE.md) | How to add a test case with a document attachment: tagged `AppFeature.ATTACHMENT` tests (1 Create + 1 Edit per page), recipe, the six existing tests |
| [modules/finance/EDIT_RULES.md](modules/finance/EDIT_RULES.md) | Central layered rules (Global > Module > Family > Page): precedence, how to use them in a data source / test, how to add a rule, page, family or module; Finance voucher catalogue |
| [modules/finance/AR_VOUCHER.md](modules/finance/AR_VOUCHER.md) | AR voucher knowledge (scenario-enum reference) |
| [modules/finance/CASH_BANK.md](modules/finance/CASH_BANK.md) | Payment leg of vouchers |
| [modules/finance/DOCUMENT_ADJUSTMENT.md](modules/finance/DOCUMENT_ADJUSTMENT.md) | Set-off mechanism (`fintag`) |
| [modules/finance/APPROVAL_WORKFLOW.md](modules/finance/APPROVAL_WORKFLOW.md) | Approval workflow framework |
| [modules/finance/FINANCE_TEST_COVERAGE.md](modules/finance/FINANCE_TEST_COVERAGE.md) | Test-class level coverage |
| [modules/inventory/INVENTORY_MODULE_OVERVIEW.md](modules/inventory/INVENTORY_MODULE_OVERVIEW.md) | Inventory/Procurement overview |
| [modules/master/MASTER_DATA_OVERVIEW.md](modules/master/MASTER_DATA_OVERVIEW.md) | Masters read/created/backfilled |
| [modules/master/LEDGER_AND_SUBLEDGER.md](modules/master/LEDGER_AND_SUBLEDGER.md) | Ledger and sub-ledger flags and types |
| [modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md](modules/master/SUBLEDGER_COMMON_ARCHITECTURE_AND_TEST_PLAN.md) | Original sub-ledger blueprint (superseded in parts) |
| [modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md](modules/master/SUBLEDGER_REVIEW_AND_REVISED_PLAN.md) | Review and revised plan: scenario enum, DB validation layer, report tree |
| [modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md](modules/master/SUBLEDGER_UI_VALIDATION_PLAN.md) | UI validation plan for the five tabbed sub-ledger master forms (Planned) |

## domain/
| File | Purpose |
|---|---|
| [domain/ERP_BUSINESS_RULES.md](domain/ERP_BUSINESS_RULES.md) | Business rules the automation depends on |
| [domain/TRANSACTION_LIFECYCLE.md](domain/TRANSACTION_LIFECYCLE.md) | GV/AP/AR state model |

## coverage/
| File | Purpose |
|---|---|
| [coverage/AUTOMATION_COVERAGE_MATRIX.md](coverage/AUTOMATION_COVERAGE_MATRIX.md) | What is automated |
| [coverage/API_ENDPOINT_COVERAGE.md](coverage/API_ENDPOINT_COVERAGE.md) | Endpoint coverage |

## examples/
| File | Purpose |
|---|---|
| [examples/EXAMPLE_INDEX.md](examples/EXAMPLE_INDEX.md) | Index of verified reference implementations |
| [examples/UI_TEST_EXAMPLE.md](examples/UI_TEST_EXAMPLE.md) | `CreateGeneralVoucher` |
| [examples/HYBRID_TEST_EXAMPLE.md](examples/HYBRID_TEST_EXAMPLE.md) | `EditGeneralVoucher` |
| [examples/API_TEST_EXAMPLE.md](examples/API_TEST_EXAMPLE.md) | `ApVoucherApiTest` |
| [examples/MASTER_CREATE_TEST_EXAMPLE.md](examples/MASTER_CREATE_TEST_EXAMPLE.md) | Master create test (`CreateVendor`, current state) and the voucher reference pattern |
| [examples/NEW_API_ENDPOINT_EXAMPLE.md](examples/NEW_API_ENDPOINT_EXAMPLE.md) | Adding an API endpoint |
| [examples/NEW_PAGE_IMPLEMENTATION_EXAMPLE.md](examples/NEW_PAGE_IMPLEMENTATION_EXAMPLE.md) | Adding a page/locator/enum |

## conventions/
| File | Purpose |
|---|---|
| [conventions/utility-layering.md](conventions/utility-layering.md) | Generic mechanics vs domain logic |
| [conventions/report-sidebar-toggle.md](conventions/report-sidebar-toggle.md) | Side-bar toggle placement standard + test case for all reports |
| [conventions/no-duplication.md](conventions/no-duplication.md) | One shared home for AP/AR/GV code |
| [conventions/api-pojo-standard.md](conventions/api-pojo-standard.md) | API POJO standard |
| [conventions/api-schema-contract-phase0.md](conventions/api-schema-contract-phase0.md) | API schema contract discovery (draft) |
| [conventions/ui-validation-common-stage.md](conventions/ui-validation-common-stage.md) | One common UI validation stage |
| [conventions/comment-tags.md](conventions/comment-tags.md) | Better Comments tag convention |
| [conventions/naming-conventions.md](conventions/naming-conventions.md) | Names for tests, ids, suites, scenario/data/DB/report/UI/API classes (read before adding a class) |
| [conventions/test-quality-guardrails.md](conventions/test-quality-guardrails.md) | Rules so new tests can fail, use their data and keep layering (read before writing a test) |

## review/
| File | Purpose |
|---|---|
| [review/VENDOR_CREATE_REVIEW_FINDINGS.md](review/VENDOR_CREATE_REVIEW_FINDINGS.md) | Vendor Create architect review: 14 findings (VR-01..VR-14) with fixes and verification |

## Other
| File | Purpose |
|---|---|
| [jenkins-profiles.md](jenkins-profiles.md) | Jenkins job to Maven profile table |
| [windows-grid-readiness.md](windows-grid-readiness.md) | Windows Grid readiness checklist (deferred) |
| [Login-Once-Per-Module-Design.md](Login-Once-Per-Module-Design.md) | Login-once-per-module design document |
| [handover/ui-validation-and-stability-2026-10-09.md](handover/ui-validation-and-stability-2026-10-09.md) | Handover note: UI validation and run stability |
| [approval/session-changes-2026-11-03.md](approval/session-changes-2026-11-03.md) | Session changes: approval workflow and AR document selector |

## Source of Truth
The directory listing of `docs/` and the first paragraph of each file.

## Status
Verified (index built from the file list, 2026-11-19).

## Last Reviewed
2026-11-20

## Known Gaps
Update this index whenever a doc is added, moved or removed.
