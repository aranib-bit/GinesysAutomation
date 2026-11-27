# How to add a test case with a document attachment

An attachment test uploads a generated file through the document's header paperclip ("Upload File" panel), checks the panel, saves the
document and then proves the file was stored (`admattached_files`). Attachment is a **test feature**, like `AppFeature.AUDIT`: only a test method
tagged `features = AppFeature.ATTACHMENT` attaches anything. The voucher flows are shared, so every other test that reuses them is untouched.

This page is the as-built how-to. Related guides: the checklist for any new
test is [NEW_TEST_FROM_SCRATCH_GUIDE](../../ai/NEW_TEST_FROM_SCRATCH_GUIDE.md) (Step 7d); Edit scenarios take their data from the central rules
([EDIT_RULES](EDIT_RULES.md)).

## 1. How it works (30 seconds)
1. `TestListener.onTestStart` copies the running method's `@FrameworkAnnotation(features=...)` into `CurrentTest` (a ThreadLocal; cleared when the test ends).
2. `VoucherAttachmentFlowSteps.enabled()` is true only when `CurrentTest.has(AppFeature.ATTACHMENT)`. `attach(...)` and `verifyStored(...)` return immediately otherwise. There is no global on/off flag (`attachment.enabled` is no longer read).
3. **Before Save** - `attach(ctx, domain, page.attachmentPanel())`: generate the file (seeded, SHA-256 + size recorded), upload it, check the **UI** listing and the single **METADATA** row, close the panel. Files are staged client-side until Save.
4. **Save as usual.**
5. **After the DB validation** - `verifyStored(ctx, domain)`: resolve `finvchmain.vchcode` from the saved document number and check the **STORAGE** row in `admattached_files`.
6. Both are soft steps; `VoucherSaveFlowSteps.finalizeAsserts(ctx)` reports them (an Edit test calls it itself when `ctx.attachment != null`).

## 2. Add an attachment test to a page - the recipe
Worked example: General Voucher (all six tests are listed in section 3; the `runVoucherCreationFlow(...)` helper below is private to `CreateGeneralVoucher` - AP and AR call their existing test method instead, e.g. `createApVoucherAdvancePayment(user, data)`). Do the steps in order.

**Step 1 - page accessor.** In the page facade (`ApVoucherAdd`, `ArVoucherAdd`, `GeneralVoucherAdd`):
```java
private final VoucherAttachmentPanel attachmentPanel = new VoucherAttachmentPanel(VoucherDomain.GV);
public VoucherAttachmentPanel attachmentPanel() { return attachmentPanel; }
```
`VoucherAttachmentPanel` scopes the paperclip to the Add/Edit window of that `VoucherDomain`. A non-voucher window needs a small subclass of `AttachmentPanel` that passes the window's scope XPath; the `entry_code` lookup in `VoucherAttachmentFlowSteps.reference(...)` then needs that document's header-code query (a voucher uses `vchcode`).

**Step 2 - insertion points (once, in the shared flow).**
- Create (a behaviour in `*PredicateFactory`): `attach(ctx, VoucherDomain.GV, page.attachmentPanel())` immediately before `VoucherSaveFlowSteps.clickSave(...)`; `verifyStored(ctx, VoucherDomain.GV)` after the DB validation and before `finalizeAsserts(ctx, ...)`.
- Edit (the test class): `attach(...)` before `clickSave`, `verifyStored(...)` after "Capture AFTER Snapshot", and at the very end `if (ctx.attachment != null) VoucherSaveFlowSteps.finalizeAsserts(ctx);` (also in a `db.available=no` early-return branch).

**Step 3 - the tagged test methods** (one Create, one Edit). They delegate to the existing flow, they do not copy it:
```java
@FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE, subModule = "FinanceGenVoucher",
        operation = AppOperation.ADD, features = AppFeature.ATTACHMENT)
@TestCaseId("FIN-GV-ADD-ATTACH")
@Test(description = "Create General Voucher with a document attachment",
        dataProvider = "FinanceGeneralVoucherData", dataProviderClass = MergedFinGeneralVoucherDataSupplier.class)
public void createGeneralVoucherAttachment(UserCredential user, MergedFinanceGeneralVoucherData data) {
    runVoucherCreationFlow(data, d -> GeneralVoucherLazyLoader.forMixedTypes(d, "createGeneralVoucherMixedTypes"));
}
```
Naming: `<create|edit><Page>Attachment`, TestCaseId `FIN-<PAGE>-<ADD|EDIT>-ATTACH` (see [naming-conventions](../../conventions/naming-conventions.md)).

**Step 4 - make each method draw exactly ONE data row.** Scenario selection is by **method name**, so add the new name explicitly:
| Where | What |
|---|---|
| `*FixtureFactory.SHOULD_RUN` (Create) | `case "createXAttachment" -> scenario == <ONE scenario>`. **AR's switch has `default -> true`: a missing case runs every scenario. GV's default is `false`: a missing case runs nothing.** |
| `Merged*DataSupplier` `switch (method.getName())` (Edit, per data mode) | add the new name next to the existing edit name (`case "editApVoucherHeader", "editApVoucherAttachment" -> ...`); GV also `isApiSupported` |
| `Db*EditDataSource.load` | AP: a branch returning one `resolveOneCandidate(jdbi, ApVoucherTagState.TAGGED)`; GV: add the name to the allow-list and `break` after the first variant (and add the case to `GeneralVoucherEditFixtureFactory`); AR: the data source already returns one voucher |
Which row is chosen matters: AP uses a TAGGED voucher because the untagged one hits a known application defect (Date editable) unrelated to attachments. Edit data comes through the central rules, so the claimed voucher can take the header edit ([EDIT_RULES](EDIT_RULES.md)).

**Step 5 - suite.** Add the class and the method to `testng-attachment.xml` (one `<test>` per attachment test, with a `<methods><include>` for the tagged method). Pin the execution-group parameter of the page's data source to `MANDATORY` where it has one: `apv.group` (AP Create and Edit), `arv.group` (AR Create), `gv.group` (GV Create), `gv.edit.group` (GV Edit). AR Edit has no group parameter (`DbArVoucherEditDataSource` returns one voucher). The `attachment` profile in `pom.xml` runs that file.

**Step 6 - record the `entry_type`.** Run once with `attachment.entrytype.<x>` blank (the row is checked and its type only logged), read the logged `entry_type` and set `attachment.entrytype.<x>` in `config/attachment.properties`.

**Step 7 - run and read.**
```powershell
.\mvnw.cmd -o test -Pattachment -Denv=clone-staging -Dtestdata.source=DB -Ddb.available=yes -Drunmode=local -Dheadless=true
```
(If `mvnw` cannot run on the machine, use the IntelliJ-bundled Maven with the ms-17.0.19 JDK; when an AI session starts the run, launch the JVM from outside its process tree.) Never run an attachment test with `-Dtest=`: that bypasses the suite XML so the user pool never initialises. `-Dfw.feature=ATTACHMENT` selects the same tests inside any suite that lists them.
Expected Extent nodes: **Attach File** (UI PASS, METADATA PASS) and **Attachment Storage Validation** (STORAGE PASS with the row's `code`, `entry_type`, size).

## 3. The six attachment tests (live-verified 2026-11-27, headless, clone-staging)
| Page | Create (TestCaseId, scenario) | Edit (TestCaseId, data) | `entry_type` |
|---|---|---|---|
| AP Voucher | `createApVoucherAdvanceAttachment` (`FIN-AP-ADD-ATTACH`, `ADVANCE_NO_TDS`) | `editApVoucherAttachment` (`FIN-AP-EDIT-ATTACH`, header edit on one TAGGED voucher) | VMP |
| AR Voucher | `createArVoucherAttachment` (`FIN-AR-ADD-ATTACH`, `DOC_NO_ADJUSTMENT`) | `editArVoucherAttachment` (`FIN-AR-EDIT-ATTACH`) | VMP |
| General Voucher | `createGeneralVoucherAttachment` (`FIN-GV-ADD-ATTACH`, `MIXED_TYPES`) | `editGeneralVoucherAttachment` (`FIN-GV-EDIT-ATTACH`, first `HEADER_ONLY` variant) | VMG |
Result of the run: 6/6 pass; every test shows UI PASS, METADATA PASS and STORAGE PASS.
The default suites that list these classes without method filters (`CreateApVoucher`, `CreateArVoucher`, `CreateGeneralVoucher`, `EditGeneralVoucher`) also pick up the new methods unless filtered. Excel data mode has no rows for the new method names (DB mode only; add `testcasename` rows to use Excel).

## 4. Configuration (`config/attachment.properties`, env override `env/<name>/attachment.properties`)
| Key | Default | Meaning |
|---|---|---|
| `attachment.file.format` | PDF | `FileFormat` to generate: PDF, PNG, JPG, DOCX (realistic documents, see [ATTACHMENT_DOCUMENT_TYPES](ATTACHMENT_DOCUMENT_TYPES.md)) or XLSX / TXT (the generic grid file) |
| `attachment.doctype` (+ `.ap` `.ar` `.gv` `.scenario`), `attachment.page.size`, `attachment.scan.*`, `attachment.qr/barcode/logo/signature.enabled` | AUTO ... | which document and how it looks: all in [ATTACHMENT_DOCUMENT_TYPES](ATTACHMENT_DOCUMENT_TYPES.md) |
| `attachment.content.profile` | MULTI_LINE_TEXT | BASIC_TEXT, MULTI_LINE_TEXT, UNICODE_TEXT, EMPTY |
| `attachment.record.count` / `attachment.random.seed` | 5 / 0 | lines; 0 = clock seed (logged in the report so a failure can be reproduced) |
| `attachment.validation.profile` | FULL_BACKEND | BASIC_UPLOAD, PERSISTENCE, FULL_BACKEND |
| `attachment.storage.mode` | DB_TABLE | default verifier (AZURE_BLOB object check: see [CLOUD_STORAGE_VALIDATION_GUIDE](CLOUD_STORAGE_VALIDATION_GUIDE.md); the row check stays) |
| `attachment.entrytype.ap` / `.ar` / `.gv` | VMP / VMP / VMG | expected `admattached_files.entry_type`; blank = logged only |
| `attachment.keep.files.on.failure` | true | keep the generated file when a check fails |

## 5. What the framework consists of
| Layer | Class (package) | Role |
|---|---|---|
| Test gating | `CurrentTest` (`com.gsl.execution`), `AppFeature.ATTACHMENT` | which running test may attach |
| File generation (generic) | `FileArtifactFactory`, `Txt/Xlsx/Pdf/Image/DocxFileGenerator`, `FileSpec`, `GeneratedFile` (`com.gsl.file.*`); documents come from `com.gsl.docsim` | seeded, deterministic file per invocation under `target/test-artifacts/<exec>/<thread>/` |
| UI component (generic) | `AttachmentPanel` (`...pagecomponent.Common.attachment`) | open panel, upload, list, download, delete (`AttachmentUi`) |
| UI component (voucher) | `VoucherAttachmentPanel` (`...Finance.Operations.Common`) | scopes the paperclip to the AP/AR/GV window via `VoucherDomain` |
| Workflow / validation (generic) | `AttachmentWorkflow`, `AttachmentValidationPlan/Service` | checks UI, METADATA, DOWNLOAD, INTEGRITY, STORAGE; PASS/FAIL/SKIP/ERROR (ERROR = infrastructure, never a data mismatch) |
| Storage (generic) | `AttachmentStorageResolver`, `DbAttachmentVerifier`, `AdmAttachedFilesDao` | read-only check of `admattached_files`; Azure is a follow-up (the resolver reports SKIP, never a false PASS) |
| Domain flow | `VoucherAttachmentFlowSteps` (`com.gsl.flow.Finance.Operations.Common`) | `attach` (before Save), `verifyStored` (after Save) |
Layering follows [utility-layering](../../conventions/utility-layering.md): only `VoucherAttachmentPanel` and `VoucherAttachmentFlowSteps` know about vouchers.

### What the DB check proves (schema probed on clone-idealdb)
`admattached_files(code, entry_type, entry_code, filename, filetype, filesize, filestorage bytea, uploadedby_ecode, uploadedon)`. `entry_code` = the document header code (voucher: `finvchmain.vchcode`); `entry_type` = document type key; `filename` is a blob path `<TYPE>/<entry_code>/<epoch>/<name>` (matched exact or `/`-suffix); `filestorage` is empty in observed rows (bytes live in Azure Blob), so the check proves the row, file name, extension, **size** and (if configured) type, and compares SHA-256 only when bytes are present. Byte-level proof needs the Azure verifier.

## 6. UI facts and pitfalls (confirmed live)
- Paperclip: `a.sidebtncolor` containing a span whose `style` references `attachment.png`; its text is the attachment count.
- "Upload File" popup: hidden `input[type=file][name=fileName]`; `sendKeys` bypasses the dialog's `accept` filter. The popup is **modal**: its own mask stays up while open, so never click through a helper that waits for the loader mask (`SeleniumUtils.click(By,...)` waits 2x100s); `AttachmentPanel.open()` uses a click without that wait.
- The popup root locator must be the ancestor holding BOTH the file input and the footer Close button; a narrower root excludes the file grid.
- Rows: first cell `data-qtip=<file name>`; actions are anchors with `i.mdi-download` / `i.mdi-delete`. Files are staged until Save; closing an unsaved form asks "Discard changes?".
- A stale element while the window re-renders is treated as "popup not open" (`popupRoot()`).
- A new Edit test that fails at Save for a date reason is not an attachment problem: see [EDIT_RULES](EDIT_RULES.md).

## 7. Add a file format
(Documents - a new type, template or layout: [ATTACHMENT_DOCUMENT_TYPES](ATTACHMENT_DOCUMENT_TYPES.md) section 6.)
Implement `FileContentGenerator` for the new `FileFormat` and register it in `FileArtifactFactory` (registry, no switch). Excel wraps `XlsxWriter`; CSV needs a library decision first.

## 8. Rules
- Upload/delete only through the UI; DB/Azure are read-only verification channels.
- Never retry an upload automatically (duplicate risk).
- No secrets, storage keys, SAS URLs or file contents in reports.
- Parallel safe: per-invocation directory/file, no static mutable state.
- Infrastructure errors (DB down) are ERROR/SKIP, never "attachment missing".

## Tests
`com.tests.attachment.AttachmentFrameworkUnitTest` (no browser/DB): hashing, determinism, name sanitising, plan profiles, resolver SKIP, DB row evaluation. Run with `-Denv=clone-staging`.

## Source of Truth
`com.gsl.attachment.*`, `com.gsl.file.*`, `com.gsl.execution.CurrentTest`, `AttachmentPanel`, `VoucherAttachmentFlowSteps`, `AttachmentConfig`, `testng-attachment.xml`; schema probed from `admattached_files` on clone-idealdb.

## Status
`-Pattachment` run, headless, clone-staging, 2026-11-27 (after the central edit rules were wired): 6/6 pass (AP, AR, GV; Create and Edit) with UI + METADATA + STORAGE PASS. The earlier GV Edit failure ("Instrument date cannot be greater than voucher date") was a data-selection problem, now prevented by the claim rules in [EDIT_RULES](EDIT_RULES.md). In the default AP suite (`-Papvoucher`, 2026-11-27) `createApVoucherAdvanceAttachment` also ran and passed (15/15 overall); `editApVoucherAttachment` is not listed in `testng-apvoucher.xml` (explicit method includes), only in `testng-attachment.xml`.
Not built: download/integrity after reopen, Azure verifier, CSV generator.

## Last Reviewed
2026-11-27

## Known Gaps
- Document type can be chosen per scenario by config (`attachment.doctype.scenario`) or by `VoucherReportData.getAttachmentDocType()`; no Excel/DB/API column feeds the latter yet.
- DOWNLOAD/INTEGRITY need the saved document reopened (Edit) - not wired into Create.
- AZURE_BLOB verifier pending (needs container/blob mapping from the `filename` path and an approved identity).
- No negative-upload, permission, multi-tenant scenarios yet; XLSX, PDF, PNG, JPG and DOCX confirmed accepted by the backend (stored byte-exact; probe 2026-11-27); TXT unconfirmed.
