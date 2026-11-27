# Attachment documents: types, formats, settings and how to add one

The attachment tests ([ATTACHMENT_FRAMEWORK_GUIDE](ATTACHMENT_FRAMEWORK_GUIDE.md)) upload a realistic supporting document (invoice, bank advice, bill ...) instead of a generic spreadsheet. The generator is `com.gsl.docsim` (generic: it knows nothing about vouchers) plus one Finance bridge, `FinanceAttachmentSubjectFactory`.

## 1. How a document is built (30 seconds)
```
voucher data --(FinanceAttachmentSubjectFactory.from + withMaster)--> AttachmentSubject --+
attachment.doctype.* / row value / payment mode --> AttachmentType -----------------------+--> DocumentModelFactory (seeded) --> DocumentModel
                                                                                          PDF:  HtmlTemplateEngine (Thymeleaf XHTML) -> PdfRenderer (OpenHTMLtoPDF)
                                                                                          PNG/JPG: the PDF page rasterised (PDFBox) + ScanEffects
                                                                                          DOCX: DocxRenderer (POI XWPF)
```
Everything unknown is generated (valid GSTIN with checksum, PAN, IFSC, PIN ...) and **seeded**: the same type + subject + `attachment.random.seed` gives the same document. The seed is logged in the report ("Generated attachment file ... seed=").

## 2. The 21 document types
| Type | PDF / PNG / JPG | DOCX | Shows |
|---|---|---|---|
| PURCHASE_INVOICE, SALES_INVOICE | yes | invoice (purchase) | party, GSTIN, items, CGST/SGST/IGST, total in words, bank, QR |
| VENDOR_QUOTATION, PURCHASE_ORDER | yes | yes | as invoice, with validity / delivery date and terms |
| DELIVERY_CHALLAN, PACKING_LIST | yes | no | challan no, vehicle, transporter, items and quantities (no prices) |
| NEFT_RECEIPT, RTGS_RECEIPT, UPI_RECEIPT, BANK_ADVICE | yes | no | UTR / reference, date, amount, remitter, beneficiary, IFSC, QR |
| BANK_STATEMENT | yes | no | eight transactions with a running balance |
| GST_CERTIFICATE, PAN_CARD | yes | no | the party's GSTIN / PAN, address; marked "Sample ... Not an official record" |
| CANCELLED_CHEQUE | yes | no | bank, IFSC, account, amount in words, CANCELLED mark |
| TRANSPORT_RECEIPT, COURIER_RECEIPT | yes | no | LR / AWB no, from-to, charges, GST, barcode (courier) |
| HOTEL_BILL, PETROL_RECEIPT, RESTAURANT_BILL | yes | no | bill no, nights / litres / table, items, GST |
| LETTERHEAD, AGREEMENT | yes | yes | letter body / six clauses and signature block |
A type asked for in DOCX that has no Word layout falls back to PURCHASE_INVOICE (logged as "Attachment document type ...").

## 3. Which type a test uploads (most specific wins)
1. the data row itself: `VoucherReportData.getAttachmentDocType()` (default `null`; a data class overrides it when its Excel / DB / API source has such a column);
2. per scenario: `attachment.doctype.scenario=LABEL=TYPE;LABEL=TYPE` (LABEL = the row's `getScenarioTypeLabel()`, e.g. `MIXED_TYPES`);
3. per page: `attachment.doctype.ap` / `.ar` / `.gv`;
4. global: `attachment.doctype` (default `AUTO`);
5. `AUTO`: by payment mode - NEFT/RTGS to NEFT_RECEIPT, cheque to CANCELLED_CHEQUE, otherwise PURCHASE_INVOICE.
Selection is a pure function (`FinanceAttachmentSubjectFactory.configuredType` / `resolveType`) covered by `DocumentSimulationUnitTest`.

## 4. Master data: whose GSTIN is on the document
With the DB available, the voucher's first sub-ledger (`slid`) is read from `finsl` (`FinSlDao.findBySlid`): GSTIN (`cp_gstin_no`), PAN, address, city, PIN and bank name / account / IFSC go on the document. The party name is the voucher's. A blank or invalid master value is **generated** (valid), never copied blank. The report logs which case applied ("Attachment document uses master data of sub-ledger ..."); without a DB the whole document is generated. A mismatch between the document and the master is therefore never a bug.

## 5. Settings (`config/attachment.properties`; every key also overridable with `-D`)
| Key | Default | Meaning |
|---|---|---|
| `attachment.file.format` | PDF | PDF, PNG, JPG, DOCX (XLSX / TXT still available) |
| `attachment.doctype`, `.ap`, `.ar`, `.gv`, `.scenario` | AUTO, blank | see section 3 |
| `attachment.qr.enabled` / `attachment.barcode.enabled` | true / true | QR of the document summary; Code 128 of the document number (invoice, courier) |
| `attachment.logo.enabled` / `attachment.signature.enabled` | true / true | synthetic logo and signature (drawn in code, never real ones) |
| `attachment.page.size` | A4 | A4, A5, LETTER (PDF and images) |
| `attachment.render.dpi` | 150 | raster resolution of PNG / JPG |
| `attachment.scan.enabled` | true | scanned-copy look for PNG / JPG |
| `attachment.scan.rotation.max.degrees`, `.blur.enabled`, `.blur.radius`, `.noise.enabled`, `.noise.level`, `.shadow.enabled`, `.crop.enabled`, `.texture.enabled` | 2, true, 1, true, 0.03, true, true, true | the individual effects |
| `attachment.scan.jpeg.quality` | 0.82 | JPEG quality |
| `attachment.watermark.enabled` / `.text` | false / COPY | diagonal watermark |
| `attachment.random.seed` | 0 | 0 = clock seed (logged) |
Configuration is Owner `.properties` only (no YAML). `AttachmentConfigCoverageTest` fails if a setting from the design has no Owner key or an Owner key has no line in the properties file.

Examples (add `-Pattachment -Denv=clone-staging -Drunmode=local -Dheadless=true`):
- scanned JPG bills: `-Dattachment.file.format=JPG -Dattachment.doctype=HOTEL_BILL`
- editable Word purchase order: `-Dattachment.file.format=DOCX -Dattachment.doctype.ap=PURCHASE_ORDER`
- small clean receipt: `-Dattachment.page.size=A5 -Dattachment.scan.enabled=false`

## 6. Add a document type
1. `AttachmentType`: add the constant (title, template name).
2. `src/main/resources/attachment/templates/<template>.html`: well-formed XHTML (self-closed tags, `&#160;` not `&nbsp;`), `th:replace="~{_style :: css}"` in the head; reuse the `_parts` fragments (`brand`, `items`, `totals`, `sign`, `bank`, `meta`). Fonts: Noto Sans only (bundled), so the rupee sign works on every OS.
3. `DocumentModelFactory`: a document-number `prefix`, an item vocabulary (`itemName`) and any type-specific facts in `extras` (read in the template as `doc.extra['name']`).
4. Word layout (optional): `DocxRenderer` + add the type to `DocxRenderer.SUPPORTED`.
5. Test: `DocumentSimulationUnitTest.allTwentyOneTypesRenderAPdfWithTheirKeyContent` loops over every constant, so a template that is not well-formed fails there; add the key-content assertion for the new type.
Never call these classes from a test: tests only set configuration; `VoucherAttachmentFlowSteps.attach` does the rest.

## 7. Rules and pitfalls
- Pure Java rendering (no Chromium): works headless on Windows and the Selenium Grid agent. Samples written for inspection go under `target/docsim-samples/`.
- `com.gsl.docsim` is excluded from `LoggingAspect` (pointcut and `aop.xml`): per-pixel code traced by the aspect floods the log and the test never finishes. Keep new engine code in that package.
- The stored size equals the uploaded size (the backend does not transform PDF / PNG / JPG / DOCX); the STORAGE check compares it.
- The PDF / DOCX bytes embed timestamps or zip times: the SHA-256 is taken from the written file, not predicted.
- Realistic but fake: GST certificate and PAN card carry the sample marking; no real logos, signatures or identifiers.

## Tests
`com.tests.attachment.DocumentSimulationUnitTest` (formatting, amount in words, model determinism / validity, every type rendered, image + scan effects, QR and barcode decode, DOCX reopen, selection chain, master data) and `AttachmentConfigCoverageTest`. Run with `-Denv=clone-staging`; the unit tests need no browser or DB.

## Source of Truth
`com.gsl.docsim.**`, `com.gsl.file.generator.{Pdf,Image,Docx}DocumentGenerator`, `FinanceAttachmentSubjectFactory`, `VoucherAttachmentFlowSteps`, `AttachmentConfig`, `src/main/resources/attachment/**`.

## Status
Built and unit-tested 2026-11-27 (all 21 types as PDF, images, DOCX for five). Live `-Pattachment` runs on clone-staging passed 6/6 with PDF, DOCX (and JPG after one panel-close timeout that passed on re-run), and with BANK_STATEMENT / HOTEL_BILL / PETROL_RECEIPT at A5.

## Last Reviewed
2026-11-27

## Known Gaps
- Not run live: PNG output across all six tests (backend acceptance of PNG proven earlier), master-data enrichment with the DB on a real sub-ledger beyond the default run, LETTER page size.
- DOCX layouts exist for five types only; the other types are PDF / image only.
- No scenario column exists yet in the Excel / DB / API data sources (`getAttachmentDocType()` is the extension point).
- Download and re-hash of the uploaded document after Save is not wired (see the attachment guide).
