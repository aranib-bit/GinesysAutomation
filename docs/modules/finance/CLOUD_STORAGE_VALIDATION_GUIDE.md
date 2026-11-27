# Cloud storage validation of attachments (object-level proof)

The DB check proves the `admattached_files` ROW (name, extension, size). The cloud check proves the OBJECT: the file the test uploaded exists in the storage account under the key the ERP stored, is readable, and has the **same size and SHA-256** as the generated file. It is read-only, off by default, and independent of the provider (Azure Blob now; AWS S3 later by configuration plus one adapter).

## 1. Turn it on (3 things)
| What | Where |
|---|---|
| Master switch | `storage.enabled=yes` (`-Dstorage.enabled=yes` per run; default `no`, the attachment tests then check the DB row only) |
| Connection string (SECRET) | environment variable `AZURE_STORAGE_CONNECTION_STRING`, **or** the line `azure.storage.connection.string=...` in the gitignored `src/test/resources/env/<env>/secrets.local.properties` |
| Container names | the namespaces in `config/storage.properties` (profile `dev`): `DOCUMENT_FINAL`, `DOCUMENT_TEMP`, `DATA_IMPORT` - set the environment variables `AZURE_STORAGE_CONTAINER_DOCUMENTS` / `_DOCUMENTS_TEMP` / `_IMPORT` or write the names in an env override `env/<name>/storage.properties` (names are not secret) |
Then run the attachment tests as usual (`-Pattachment ...`): after the existing **Attachment Storage Validation** node a second soft node, **Attachment Object Validation**, appears.

## 2. Secrets: never in chat, git, config, reports or logs
- Local IntelliJ: put the line in the gitignored `secrets.local.properties`, or set `AZURE_STORAGE_CONNECTION_STRING` in the Run Configuration's environment variables (do not commit a shared run configuration containing it). Do not pass it with `-D` on a Maven command line (visible in process lists and logs).
- Jenkins: no pipeline change is needed. The pipeline already copies the secret FILE credential `gsl-secrets-<env>` to `src/test/resources/env/<env>/secrets.local.properties` for the run and deletes it afterwards (Jenkinsfile, "Run Tests" stage). Add one line `azure.storage.connection.string=<value>` to that credential's file. Alternatively bind a Secret text credential to `AZURE_STORAGE_CONNECTION_STRING` inside that stage only.
- `SecretRedactor` strips connection strings, account keys, SAS tokens (`sig=`) and bearer tokens from every message the module reports.
- The account key has full rights. The module is read-only by construction (`ObjectStorageProvider` has no write method; a unit test asserts it), but prefer a read-only SAS or an Entra identity with "Storage Blob Data Reader" (`auth.mode=DEFAULT_CREDENTIAL`) for CI.

## 3. What is checked and what each result means
Modes (`storage.validation.mode`): `EXISTS_ONLY`, `METADATA`, `FULL_INTEGRITY` (default: one streaming read gives byte count and SHA-256, compared with the generated file's), `FORMAT_VALIDATION` (additionally checks the magic bytes of PDF / PNG / JPG / DOCX).
Key (confirmed live 2026-11-28): the object is `<enterprise_id>/<instance_id>/<TYPE>/<entry_code>/<epoch>/<name>` in the `DOCUMENT_FINAL` container. `admattached_files.filename` holds only the part after the two ids; `enterprise_id` / `instance_id` are the single row of `gateway.packdef` of the DB under test (different per ERP instance, read at run time, never configured). Template: `{enterpriseId}/{instanceId}/{storedObjectKey}`; the stored key must be the tail of the resolved key, otherwise PATH_MISMATCH. Keys are built with `/` (never `java.nio.file.Path`) and empty / `.` / `..` segments are rejected.
| Status | Report result | Meaning |
|---|---|---|
| PASSED | PASS | object found, size and SHA-256 equal the generated file |
| STORAGE_VALIDATION_DISABLED, INTEGRITY_NOT_VERIFIABLE | SKIP | switch off, or no independent hash to compare: never a false PASS |
| OBJECT_NOT_FOUND, CONTAINER_OR_BUCKET_NOT_FOUND, PATH_MISMATCH, METADATA_NOT_FOUND | FAIL | wrong or missing key / container / DB metadata |
| SIZE_MISMATCH, CHECKSUM_MISMATCH, DOWNLOAD_INCOMPLETE, FORMAT_VALIDATION_FAILED | FAIL | bytes differ from what was uploaded |
| AUTHENTICATION_FAILED, AUTHORIZATION_FAILED, CONNECTION_FAILED, TIMEOUT, CONFIGURATION_ERROR, PROFILE_NOT_FOUND, PROVIDER_NOT_REGISTERED, DOWNLOAD_FAILED, UNKNOWN_STORAGE_ERROR | ERROR | infrastructure, not a product defect (401/403 is never reported as "missing") |
Only connection failures and timeouts are retried (`storage.validation.retry.count`, `.interval.millis`); a mismatch is never retried.
Without a DB (`db.available=no`, e.g. qaprod) the key cannot be resolved: the check SKIPs with a clear status instead of guessing.

## 4. Configuration map (`config/storage.properties`, Owner + prefix scheme; no YAML)
| Setting | Key |
|---|---|
| enable / active profile | `storage.enabled`, `storage.profile` |
| mode, timeout, retry, source checksum, format validation | `storage.validation.mode`, `.timeout.seconds`, `.retry.count`, `.retry.interval.millis`, `.verify.source.checksum`, `.verify.file.format` |
| provider of a profile | `storage.profile.<p>.provider` (`AZURE_BLOB` / `AWS_S3`) |
| account, endpoint, HNS, region | `storage.profile.<p>.account.name`, `.endpoint`, `.hns.enabled`, `.region` |
| authentication selector | `storage.profile.<p>.auth.mode` (`CONNECTION_STRING`, `DEFAULT_CREDENTIAL`); the secret itself is never in this file |
| logical category to container | `storage.profile.<p>.namespace.DOCUMENT_FINAL` / `DOCUMENT_TEMP` / `DATA_IMPORT` |
| path strategies | `storage.profile.<p>.path.<document|temporary-document|data-import>.namespace` / `.template` (allow-listed variables only) |
The dev profile is `g1erpstoragedev` (Azure Blob, key connection, HNS disabled). A `${NAME}` value resolves through environment / `-D` / `secrets.local.properties`; unresolved means blank and is reported as CONFIGURATION_ERROR when used.

## 5. Add a provider (AWS S3 next)
Implement `ObjectStorageProvider` (+ a `StorageProviderFactory`) under `com.gsl.infrastructure.storage.providers.<name>`, register it in `StorageProviderRegistry`, add the `StorageProviderType` constant, and run the shared `ObjectStorageProviderContract` against it (the in-memory provider already passes it). No SDK type may appear outside `providers.*`.

## Tests
`com.tests.storage.StorageValidationUnitTest` and `InMemoryProviderContractTest` (no network, no secrets): key safety, path templates, config, registry errors, integrity (match, size / checksum mismatch, truncated stream, no hash), redaction, status mapping. `-Denv=clone-staging`.

## Source of Truth
`com.gsl.infrastructure.storage.**`, `com.gsl.attachment.storage.ObjectStorageVerifier`, `VoucherAttachmentFlowSteps.verifyStored`, `config/storage.properties`, `StorageConfig`.

## Status
Built and unit-tested 2026-11-27. **Live 2026-11-28 on clone-staging** (account `g1erpstoragedev`, containers `doc-attachments` / `doc-attachments-temp` / `excelimport`, `-Pattachment`, PDF): 6/6 pass with the object check PASS (size and SHA-256 equal the generated file). An earlier run failed OBJECT_NOT_FOUND until the tenant folders were added to the key. The account and containers are per ERP instance: set them in `env/<env>/storage.properties`.

## Last Reviewed
2026-11-27

## Known Gaps
- `db.available=no` (built 2026-11-28): the location comes from the ERP API instead of the DB - tenant ids from `storage.tenant.enterprise.id` / `.instance.id` (env config), else the license API (`/ginesysapi/api/admin/LicenseManager/licensedetail`); voucher code from the voucher list (`POST /Finance/api/vouchers/<segment>`); stored key + size from `GET .../<segment>/rootview?code=` (`result.attachment.files[]`). The bytes are STILL downloaded from Azure and hashed (the API only says where the file is). `storage.location.source=AUTO|DB|API` forces a route (API with a DB on is the way to test it); `LOCATION_NOT_RESOLVABLE` = SKIP when nothing can resolve it. Live: probe of all three calls and 6/6 pass with `-Dstorage.location.source=API` (voucher code was passed from the DB in that run, the list-by-number call was proven by the probe only). Not run: a real `db.available=no` suite (test data must then come from the API data mode). Admin license call needs a user allowed to call it: set the two tenant ids in config when it is not.
- Temp-to-final lifecycle (`DOCUMENT_TEMP`) and `DATA_IMPORT` checks are configured but not exercised.
- AWS S3 adapter not written; Jenkins needs the one secret-file line (no Jenkinsfile edit).
