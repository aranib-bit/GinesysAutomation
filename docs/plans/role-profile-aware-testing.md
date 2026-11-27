# Plan: Role / Profile / Site-allocation aware test cases

## Context
The framework treats every logged-in user as interchangeable. `UserCredential` is `(username, password, Set<UserType> types, LoginType, executionSet, groupId)`; tests declare no user, and `UserPool` picks only by `UserType`. Nothing checks what a user is *allowed* to see or do, so permission-related defects (hidden menu, disabled Save/Release, wrongly-allowed action, API 403) are never tested, and tests silently pass or fail depending on which pooled user they happened to get.

Earlier direction (memory `project_userpool_webapi_publicapi_direction`): "Role and Profile will be added to UserPool later". Your decision now:
- Role, profile and site allocation **change at run time**, so they are **not static columns** in `UsersList.xlsx`. They are resolved from the application's API (users page / user details) for the login id.
- **Expected rights also come from API responses**, not an Excel matrix.
- Scope: **all four** test families (menu visibility, action enabled/disabled, profile flags, API access denied).

Keep the three dimensions separate (memory `feedback_data_source_vs_run_mode`): data source, run mode, validation channel. Role/profile is a *fourth* dimension (user entitlement) and must not be folded into any of them.

## Reference facts (verified)
Code (explorer pass):
- `testdata/UserCredential.java`, `UserCredentialLoader.java` (ignores unknown columns), `UserPool.java` (acquire by type only, shared UI+WEBAPI lock), `driver/SessionPool.java` `createSession` (~line 496, decides which user a session gets), `driver/SessionManager.ensureLoggedIn`.
- `approval/service/UserDirectory`, `api/ApiUserDirectoryGateway` already call `GlobalUser/GetListOfGlobalAppEmpUsers` (paged) and return `DirectoryUser{userCode, username, roleId, roleName, extinct, employeeNo}`. `approval/auth/ApproverSessionService` + `UsersListCredentialSource` give API sessions for named users. **This is the reuse base for resolving role.**
- `AppFeature.ROLE` / `PROFILE` constants exist, unused. `IVoucherGridAction.permissionKey(VoucherDomain)` -> `database/MenuOperationKey.build(menuShortcode, opShortcode)` is "prepared but unconsumed" for exactly this feature. `itemInOpenMenuLocator()` already reads `aria-disabled='false'`.
- No DAO reads role/permission tables; `pages/enums/Admin/Security` is empty; `FrameworkAnnotation` has no user/role attribute.

DB (idealdb, main schema) — used for discovery and optional cross-check only:
- `hrdemp` (ecode, abbre, rlcode, profcode, ...), `hrdemp_ou` (hrdemp_code, admou_code, admsite_code, default_site)
- `admrole` (rlcode, rlname, profcode, roletype), `admprof` (profcode + ~120 behaviour flags e.g. `adjust_mandatory_ap`, `allow_advance_ap`, `allow_pdc_entry`). Release/Revert/Auto Release come from the **role** (`rolemenuoperation`), not from the profile, per your correction.
- `rolemenu` (roleid, mdmenuid, mdmenushortcode), `rolemenuoperation` (rolemenuid, mdappoperationid, roleid), `mdmenu` (sys_shortcode, sys_name, sys_isauthorizable, app_type), `mdappoperation` (sys_shortcode), `mdmenuappoperation`, `int$class_role`.
- Role (Partner) uses the same role tables; user profile is `admprof`; API user = `hrdemp`.

## Design

### 1. Entitlement model (new, generic, no domain types)
Package `com.gsl.entitlement` (generic mechanics; domain wiring lives near the voucher code, per utility-layering convention):
- `UserEntitlement` (immutable): `loginId, roleCode, roleName, profileCode, Set<String> menuShortcodes, Map<String, Set<String>> menuOperations (menu -> op shortcodes), Map<String,Object> profileFlags, Set<String> allocatedSiteCodes, defaultSite, resolvedAt`.
- `EntitlementSource` interface (`resolve(loginId)`), implementation `ApiEntitlementSource`. Optional `DbEntitlementSource` (read-only, used only for cross-check, never required, so API-only runs still work — respects `db.available`).
- `EntitlementResolver`: per-run cache keyed by loginId with **TTL / explicit refresh** because rights change at run time; `refresh(loginId)` called at session bind and before each permission assertion that follows a role change.
- Reuse `ApiUserDirectoryGateway`/`UserDirectory` for role id/name; add the missing calls (profile, site allocation, role menu/operation grants) after discovery step 0.

### 2. API discovery — DONE from your HARs (qafeature, `…/WebAPI/api/…`, header `ginesysauth` only)
All responses are `{result, success, error}`. Endpoints to add to `WebApiEndpoints` with POJOs:

| Need | Endpoint | Key fields |
|---|---|---|
| Login id -> role + profile | `POST GlobalUser/GetListOfGlobalAppEmpUsers` (already used by `ApiUserDirectoryGateway`). Body: `availableSites[], connectedSite, connectedSiteOUCode, workDate, page, start, limit, filter=[{property:eno/name/email…, operator:like, value:<login>}]` | `ecode, eno, abbre, rlcode, rlname, profcode, profname, ext (extinct), userType, reportRole, source, ssoStatus` |
| Same, by user id | `GET globaluser/getadminusers?id=<ecode>` | same fields |
| Profile flags | `GET AdmProfile/GetProfile?code=<profcode>`; all profiles: `POST Security/GetListOfProfiles` (or `GetListOfAdmRoles`, which embeds `admProf` per role) | ~120 flags as `Y/N/W/S` strings, e.g. the six Finance-tab flags listed in test family 3. The profile also carries `finCanRelease/finCanRevert/finAutoRelease`, but the effective Release/Revert/Auto Release rights are the role's operations; the plan ignores those three profile fields (confirm in P0b whether the app ever reads them). |
| Role header | `GET retailrole/getrole?id=<rlcode>`, list `POST retailrole/getlistofroles` (userCount, profCode, roleType) | name, isExtinct, profCode, localPolicy |
| Role menu + operation grants | `GET retailrole/getrolemenumodules?roleId=<rlcode>&workDate=…&node=root` (~160 KB tree) | tree of `{id (= mdmenu shortcode, e.g. FinanceAPVoucher), text, leaf, checked, operations[{id,name,checked}]}`; 279 leaf menus, ops e.g. Add/Edit/Delete/Release/Revert/Print/Auto Release/Workbench/Approve |
| Role -> import classes | `GET import/getroleclasslist?roleId=…` | `code, selected` (e.g. APVCHIMPORT) |
| Site allocation (user) | `GET Security/GetAssignedSiteForAdmUser?id=<ecode>&workDate=…` (all sites, `selected` flag; ~3 MB, 934 rows) and `GET Security/GetSiteForAdmUser?id=<ecode>` (the user's sites, 5 for the HAR user) | `code, name, ouCode, ouName, siteType, isDefault, selected` |
| Support | `Security/GetListOfUserGroup`, `ReportManagement/GetReportRoles`, `userrolepolicy/getlistofpolicies` (site policy) | optional |

Findings that shape the design:
- Entitlement of user U = {role via `rlcode`, profile via `profcode` (profile is attached to the user *and* to the role: `admrole.profcode`), operations via the role's menu tree, sites via `GetSiteForAdmUser`}. All of it is available by API; no DB needed. Menu ids in the tree equal `mdmenu.sys_shortcode`, and `operations[].name` is the per-menu label (`mdmenuappoperation.sys_label`, e.g. "Edit" for generic op id 2 "Save"), so the existing `MenuOperationKey` (menu shortcode + op shortcode) maps directly.
- These are **admin-screen APIs**: they are called with an admin-capable session (e.g. `RoleAll`/`abarman` pool user), not with the user under test. So the resolver needs its own "entitlement reader" session, acquired like the approval `ApproverSessionService`, and must never consume a user needed by tests.
- Profile flag values are tri-state strings (`Y/N`, plus `W`arn/`S`top for alerts) — modelled as strings/enum, not booleans.
- In the HAR the test role `RoleAll` has every operation `checked=true` and profile Default has all finance flags `Y`; a **restricted role/profile (e.g. `unauthorised` profcode 1054, other roles in `getlistofroles`) is needed for negative tests.** Which users hold them per environment is unknown until the resolver lists it.
- Every user is visible in the 1,975-row user list (including 1,897 `perftest*` users); resolver must filter by login, never page the whole list.
- Still unseen (not in HARs): the *post-login* payload the UI itself uses to hide menus/actions, and the API's refusal response for a forbidden operation. P0b captures one HAR as a restricted user (login, open Finance menu, open an AP voucher Actions menu, attempt a forbidden call) — needed for tests 1, 2 and 4.

Oracle caveat: expected rights come from admin APIs while observed behaviour comes from the app's runtime permission path; they are different code paths, so a mismatch is a real finding. When `db.available=true` an optional cross-check compares the API tree with `rolemenu/rolemenuoperation/admprof`.

Risk to state in the report: if the app's own API is the oracle for what the app's UI shows, a bug in that API cancels out. Mitigation: a lightweight `EntitlementConsistencyCheck` (API vs DB `rolemenu`/`rolemenuoperation`/`admprof`) runs when `db.available=true`, and reports a mismatch as its own finding.

### 3. Selecting users by entitlement
Because entitlement is dynamic, selection is **resolve-then-filter**, not column-based:
- At suite start (or lazily on first request) `UserPool` resolves entitlement for each candidate UI/WEBAPI user via `EntitlementResolver` (parallel, bounded).
- New `UserRequirement` (value object): `rolePredicate`, `profileFlagPredicates`, `requiredMenus/operations`, `siteRequirement`, plus `mustHave`/`mustNotHave` for negative tests ("a user *without* Delete on AP voucher").
- `UserPool.acquireSet1User(type, label, UserRequirement)`: same fair-lock/queue code, extra filter; throws `SkipException` with the unmet requirement named when no user qualifies (same pattern as today's "no user of type"). Prefer single-type users, keep the shared UI+WEBAPI lock rules unchanged.
- Declaration: new annotation attributes on `FrameworkAnnotation` (e.g. `userRole`, `userProfileFlags`, `requiresOperation`, `deniedOperation`) or a separate `@RequiresUser` read by `AnnotationMethodInterceptor`/`WebTest.setUp`; `SessionPool.createSession` honours it so the session is created for a matching user. Idle pooled sessions are only reused if their user's entitlement still satisfies the requirement.
- Note: `SessionPool` reuse currently ignores identity; this is the most invasive change and needs the impact-analyzer before coding.
- Add `role`, `profile`, `sites` to the **run report** header for every test (observed values, not expected), so any failure shows who was logged in.

### 4. Test families
Each family computes **expected from the entitlement API**, observes the UI/API, and emits report rows through the existing validation-stage/report pattern (`VoucherUiValidationStage`, `ValidationSwitches` — add `validation.rights.enabled`/`report.validation.rights.enabled`).
1. **Menu visibility**: for a user, expected = `menuShortcodes`; observe side-menu/top-module menu (`NavigationUtils`, menu enums, `TopModuleMenuComponent`); assert every authorised menu present and every unauthorised menu absent (read the DOM, no ExtJS injection per `feedback_native_ui_over_extjs`; no positional xpath indexes).
2. **Action enabled/disabled** (role operations, including Release, Revert, Auto Release): wire `IVoucherGridAction.permissionKey` + `MenuOperationKey` (already prepared) to `menuOperations`; open Actions menu on GV/AP/AR list/voucher, read `aria-disabled`/presence for Save, Edit, Delete, Revert, Release; compare. Start with GV, then AP/AR through the shared `VoucherSaveFlowSteps`/`VoucherEditFlowSteps`.
3. **Profile flags** (profile-driven behaviour only). Your Profile > Finance tab screenshot shows exactly six Finance security settings; mapped to API/DB flags (confirm names in P0 against `GetProfile`):
   | Profile screen label | Flag |
   |---|---|
   | Allow post dated Voucher entry in Finance | `allowPDCEntry` / `allow_pdc_entry` |
   | Allow on account payments in Accounts Payable | `allowAdvanceAP` / `allow_advance_ap` |
   | Allow quick set-off in Document Adjustment | `allowQuickSetOff` / `allow_quick_setoff` |
   | Allow Vendor Payment in excess of Outstanding | `allowVendorExcessPayment` / `allow_vendor_excess_payment` |
   | Allow to override Cash Discount rule while processing payments | `allowCdRuleOverride` / `allow_cdrule_override` |
   | Allow to populate exception rate for Advance Payments and Manual TDS Journals | `allowTdsExpRateAPTdsJrn` / `allow_tdsexprate_aptdsjrn` |
   `adjustMandatoryAP` is **not** on the Finance tab (likely another tab, Procurement or Inventory); keep it out of the first finance set until its screen is confirmed. Each flag gets a small spec: flag value -> observable UI/API behaviour -> assertion, with both Y and N variants using users whose profile differs.
   - **Role-driven operations are tested in family 2, not here**: Release, Revert and Auto Release (`fin_canrelease/canrevert/autorelease` equivalents) come from the role's operations on the voucher menu. Auto Release also decides posted-vs-unposted (`release_status U`) after save, tying into the approval workflow.
4. **API access denied**: for a WEBAPI session as a user lacking the operation, call the endpoint and assert refusal using existing `ApiAssert` + status-code helpers; also positive control with a permitted user. Use an `api-endpoint-builder` pass only if a new call is needed.
5. **Site allocation**: sites in voucher site pickers/list filters equal `allocatedSiteCodes`; a voucher at a non-allocated site is not creatable (extends `ReferenceSiteAmountRegistry`/site backfill selection so backfill never picks a site the executing user cannot use — this likely also explains some existing "data-lack" skips).

### 5. Existing flows that must become entitlement-aware
- Approval workflow: approver resolution already uses roles; keep it, but feed `UserEntitlement` in so an approver without approve right is reported as CONFIGURATION_ERROR before the level loop.
- Backfill strategies and data-gathering run under whichever user holds the session; assert they never silently use a lower-privileged user (skip with named reason instead).
- Reports: failures where the root cause is entitlement get a new `RootCauseCategory.PERMISSION` (RootCauseClassifier already exists).

### 5b. Profile flags are per module (Finance first)
The profile screen has one tab per module (Inventory, Procurement, Sales & Distribution, Finance, Production), each with its own flags. Design: a **profile flag registry** (Excel, e.g. `Finance/ProfileFlagSpec.xlsx`, no hardcoding) with columns `module, screenLabel, apiField, dbColumn, valueSet, observable, testId, status`. Only Finance rows are `TESTED` in the first release; other modules' flags are listed with status `UNTESTED` and are caught by the guard below, so adding Inventory/Procurement later is just filling rows plus a test per row. Also record whether a flag is on the profile tab or elsewhere (`adjustMandatoryAP` unconfirmed).

### 5c. Coverage guard — fail loudly when something new is untested
Purpose: a new page (menu), new operation on a page, new role, new profile or new profile flag must never go unnoticed.

Inventory (read live from the app by the admin entitlement session, same APIs as section 2):
- **Menus + operations**: `getrolemenumodules` tree of a reference role with everything granted (e.g. `RoleAll`) -> set of `(menuShortcode, operationName)` pairs (279 leaf menus today).
- **Roles**: `retailrole/getlistofroles` -> role codes (+ a grants fingerprint per role: hash of its checked menu/operation set, so a *changed* role is detected, not just a new one).
- **Profiles**: `Security/GetListOfProfiles` -> profile codes (+ fingerprint of flag values).
- **Profile flags**: the field names of `GetProfile` (a new field = new setting).
- **Sites policy / classes** (optional): `getroleclasslist` codes.

Coverage manifest (Excel, committed per environment-independent where possible, e.g. `src/test/resources/Rights/RightsCoverage.xlsx`), one sheet each for menus/operations, roles, profiles, profile flags. Row = `key, kind, status (COVERED | WAIVED | NEW), testId or waiverReason, owner, waivedUntil`. Rules:
- COVERED requires a `testId` that actually exists (the guard greps the test registry / `@FrameworkAnnotation` ids, so a deleted test turns the row stale).
- WAIVED requires reason + owner + expiry date; expired waivers fail.
- A key found in the app but absent from the manifest = **NEW/UNTESTED**. A manifest key no longer in the app = **STALE** (also reported).
- A role/profile whose fingerprint differs from the recorded one = **CHANGED** (re-verify).

Behaviour:
- Runs as a dedicated cheap test `RightsCoverageGuardTest` at the start of the rights suite and in nightly profiles (API only, no browser, no DB needed).
- Strict mode (`rights.coverage.strict=true`, default on Jenkins mandatory profiles): any NEW/STALE/CHANGED/expired-waiver item **fails the build** with a table: `kind | key | name | how discovered | what to do`. Local runs default to warn.
- The report gets a "Rights Coverage" node: totals covered/waived/new, and the full list of untested items, so it is visible even when the build passes with waivers.
- Helper `RightsCoverageManifestWriter` (manual command, never automatic) appends NEW keys to the manifest with status `NEW` so the user only has to assign a test or a waiver; it never marks anything COVERED itself.
- Scope filter: the guard honours `rights.coverage.scope` (e.g. `Finance`) so Finance-only first release does not fail on other modules; out-of-scope modules are reported as `OUT_OF_SCOPE` (counted, listed, never silent) and the scope list lives in config, not code.

### 6. Phases
- P0 Discovery: **done for admin APIs (HARs above).** P0b: one more HAR as a restricted user (post-login menu payload, forbidden-action response); verify API vs DB for 2-3 users; write `docs/conventions/entitlement.md`.
- P1 Model + resolver + unit tests (`-Denv=clone-staging`, per `feedback_unit_tests_in_clone_staging`), consistency check vs DB. Exit: resolver returns role/profile/flags/ops/sites for a login with a fake and a live source.
- P1b Coverage guard (inventory readers, manifest Excel + loader, strict/warn modes, report node, unit tests with fake inventory) — built early so every later test registers its `testId` in the manifest. Exit: guard fails on an injected new menu/role/profile/flag and passes when covered or waived.
- P2 `UserRequirement` + UserPool/SessionPool filter + annotation + report header; unit tests with fake `EntitlementSource`.
- P3 Menu visibility tests (smallest UI surface) — live-prove on staging.
- P4 Action enabled/disabled on GV, then AP/AR.
- P5 Profile-flag tests (finance flags).
- P6 API denied tests.
- P7 Site-allocation tests + backfill site guard.
- P8 Jenkins profile (e.g. `rights-mandatory`), doc updates, doc-auditor pass.
Rule from `feedback_rerun_failed_only_then_full`: verify fixes by re-running only failed scenarios.

## Critical files
- Modify: `testdata/UserPool.java`, `testdata/UserCredential*` (unchanged shape; entitlement kept in a separate cache so the record stays additive), `driver/SessionPool.java`, `driver/SessionManager.java`, `annotations/FrameworkAnnotation.java`, `listeners/AnnotationMethodInterceptor.java`, `listeners/SuiteDataLoader.java`, `pages/enums/Finance/Operations/Common/IVoucherGridAction.java`, `database/MenuOperationKey.java`, `diagnostics/RootCauseCategory.java`/`RootCauseClassifier.java`, `config/ReportConfig.java` + env `report.properties`.
- Add: `com.gsl.entitlement.*`, API clients/POJOs under `com.gsl.api.client`/`webapi` for the discovered endpoints (POJO standard, memory `project_api_pojo_standard_and_k6_merge`), rights test classes under `src/test/java/com/tests/...`, suite XML + Maven profile.
- Reuse: `ApiUserDirectoryGateway`, `UserDirectory`, `ApproverSessionService`, `UsersListCredentialSource`, `ApiAssert`, validation stage/report nodes, `WaitConfig`.

## Constraints to honour
- No timeout/threshold raising; capture page state on flakes (memory). Values (flag lists, menu names) in config/Excel, not hardcoded. No hardcoded absolute paths. No `[n]` xpath indexes unless proven needed.
- API-only runs must work with `db.available=false`; DB is cross-check only.
- PUBLICAPI stays outside UserPool.

## Verification
1. Unit tests (`Entitlement*UnitTest`, `UserPoolRequirementUnitTest`) pass with `-Denv=clone-staging` using IntelliJ-bundled Maven + JDK 17 (memory `project_mvn_build_environment`).
2. Live on staging: resolver output for 3 users (different roles/profiles) matches DB queries on `hrdemp/admrole/admprof/rolemenuoperation`.
3. Run each family for one permitted and one denied user; report shows role/profile/sites per test and expected-vs-observed rows; a deliberate change of a user's role in the Admin page mid-run is picked up after `refresh`.
4. Re-run only failed scenarios; no full-suite run.

## Risks and mitigations
| Risk | Mitigation |
|---|---|
| API oracle and app share a bug | DB cross-check when `db.available=true`; differing code paths (admin API vs runtime permission path) |
| Rights change mid-run | TTL cache + `refresh` at session bind and before permission assertions; fingerprint compare |
| SessionPool identity change breaks reuse/perf | impact-analyzer first; requirement-less tests keep today's path unchanged |
| Admin reader session starves the pool | dedicated reader user excluded from test acquisition, or reuse a live session (as `ApproverSessionService`) |
| No restricted user in an environment | skip with named reason; later, create via Admin APIs |
| 3 MB site payload, 160 KB menu tree | fetch per user once per TTL; cache by role code/profile code, not per user |
| Guard noise from out-of-scope modules | `rights.coverage.scope` + `OUT_OF_SCOPE` reporting |

## Deliverable file
On approval the same content is also saved as `docs/plans/role-profile-aware-testing.md` in the project (plan mode allows only the plan file now).

## Open items for later confirmation
- P0b HAR as a restricted user (Fiddler MCP is disconnected; a manual HAR works).
- HARs contain a `ginesysauth` token and user data (mobile/email) — they stay on your Desktop; fixtures made from them must be scrubbed.
- GeneralVoucher's menu id was not found by the name patterns I tried ("GeneralVoucher"); confirm its shortcode from the tree during P1.
- Which test users (or role/profile combinations) exist per environment; if none lacks a right, test setup must create a restricted role/user through the Admin APIs (decide after P0).
