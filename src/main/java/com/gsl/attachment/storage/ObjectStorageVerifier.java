package com.gsl.attachment.storage;

import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.model.AttachmentStorageMode;
import com.gsl.attachment.validation.AttachmentCheck;
import com.gsl.attachment.validation.AttachmentCheckResult;
import com.gsl.config.StorageConfig;
import com.gsl.database.DbAvailability;
import com.gsl.file.model.GeneratedFile;
import com.gsl.infrastructure.storage.StorageRuntime;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.attachment.AdmAttachedFilesMetadataRepository;
import com.gsl.infrastructure.storage.attachment.ErpAttachmentApi;
import com.gsl.infrastructure.storage.attachment.AttachmentMetadata;
import com.gsl.infrastructure.storage.attachment.AttachmentMetadataRepository;
import com.gsl.infrastructure.storage.attachment.UploadArtifactFingerprint;
import com.gsl.infrastructure.storage.path.AttachmentLocationResolver;
import com.gsl.infrastructure.storage.reporting.AttachmentStorageReportLogger;
import com.gsl.infrastructure.storage.result.SecretRedactor;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationResult;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

import java.util.List;
import java.util.function.Supplier;

/**
 * The object-level storage check: the bytes the application stored in the cloud (not just the {@code admattached_files} row) have the size and SHA-256
 * of the file that was uploaded. Reads the ERP row for the stored key, resolves the namespace and exact key through the active storage profile, then
 * asks the provider-neutral validation service. Read-only; nothing here names Azure or AWS.
 *
 * <p>Outcomes map onto the check statuses: verified = PASS; a wrong object (missing, wrong size/hash, truncated) = FAIL; credentials, network or
 * configuration problems = ERROR (never reported as "missing"); {@code INTEGRITY_NOT_VERIFIABLE} and a disabled module = SKIP (never a false PASS).
 */
public final class ObjectStorageVerifier implements AttachmentStorageVerifier {

    private final Supplier<StorageConfig> config;
    private final Supplier<StorageRuntime> runtime;
    private final AttachmentMetadataRepository repository;

    public ObjectStorageVerifier() {
        this.config = StorageRuntime::config;
        this.runtime = StorageRuntime::get;
        this.repository = new AdmAttachedFilesMetadataRepository();
        this.customRepository = false;
    }

    /** True when a repository was injected (tests): it is always used, whatever {@code db.available} says. */
    private final boolean customRepository;

    public ObjectStorageVerifier(Supplier<StorageConfig> config, Supplier<StorageRuntime> runtime, AttachmentMetadataRepository repository) {
        this.config = config;
        this.runtime = runtime;
        this.repository = repository;
        this.customRepository = true;
    }

    @Override
    public AttachmentStorageMode mode() {
        return AttachmentStorageMode.AZURE_BLOB;
    }

    @Override
    public AttachmentCheckResult verify(AttachmentReference reference, GeneratedFile expected) {
        StorageConfig cfg = config.get();
        if (!DbAvailability.parseFlag(cfg.enabled())) {
            return AttachmentCheckResult.skip(AttachmentCheck.STORAGE, "storage.enabled=no - object check skipped");
        }
        try {
            List<AttachmentMetadata> rows;
            if (customRepository || useDb(cfg)) {
                if (reference.getEntryCode() == null || reference.getEntryCode().isBlank()) {
                    return AttachmentCheckResult.skip(AttachmentCheck.STORAGE, "no entry code (the document was not found): the object check is skipped");
                }
                rows = repository.findByEntryCode(reference.getEntryCode());
            } else {
                // db.available=no: the ERP's own API reports the stored key (voucher list -> code, rootview -> attachment files).
                String segment = ErpAttachmentApi.segmentFor(reference.getDocumentType());
                if (segment == null || reference.getDocumentNumber() == null || reference.getDocumentNumber().isBlank()) {
                    return AttachmentCheckResult.skip(AttachmentCheck.STORAGE, StorageValidationStatus.LOCATION_NOT_RESOLVABLE
                            + ": db.available=no and no API route for document type " + reference.getDocumentType());
                }
                Long code = reference.getEntryCode() != null && !reference.getEntryCode().isBlank() ? Long.valueOf(reference.getEntryCode())
                        : ErpAttachmentApi.findVoucherCode(segment, reference.getDocumentNumber());
                if (code == null) {
                    return AttachmentCheckResult.skip(AttachmentCheck.STORAGE, StorageValidationStatus.LOCATION_NOT_RESOLVABLE
                            + ": the voucher list API does not show " + reference.getDocumentNumber());
                }
                rows = ErpAttachmentApi.fetchAttachments(segment, code);
            }
            AttachmentMetadata row = rows.stream().filter(m -> DbAttachmentVerifier.nameMatches(m.getStoredObjectKey(), expected.getFileName()))
                    .findFirst().orElse(null);
            if (row == null) {
                return AttachmentCheckResult.fail(AttachmentCheck.STORAGE, expected.getFileName(), "no ERP attachment row",
                        StorageValidationStatus.METADATA_NOT_FOUND + ": no admattached_files row for the uploaded file name");
            }
            StorageRuntime rt = runtime.get();
            String profileName = cfg.activeProfile();
            AttachmentLocationResolver.Resolution res = rt.resolver().resolveChecked(row, rt.profile(profileName));
            StorageObjectLocation location = res.location();
            if (!res.pathMatchesStoredKey()) {
                return AttachmentCheckResult.fail(AttachmentCheck.STORAGE, res.storedKey(), location.objectKey(),
                        StorageValidationStatus.PATH_MISMATCH + ": the key resolved from the storage profile differs from the key the ERP stored");
            }
            StorageValidationResult result = rt.validation().validate(row.getAttachmentId(), location,
                    UploadArtifactFingerprint.from(expected), StorageRuntime.settings(cfg));
            AttachmentStorageReportLogger.log(result);
            return toCheck(result, expected);
        } catch (StorageException e) {
            return AttachmentCheckResult.error(AttachmentCheck.STORAGE, e.status() + ": " + SecretRedactor.redact(e.getMessage()));
        } catch (RuntimeException e) {
            return AttachmentCheckResult.error(AttachmentCheck.STORAGE, "object check failed (" + e.getClass().getSimpleName() + "): "
                    + SecretRedactor.redact(e.getMessage()));
        }
    }

    /** DB route when allowed and available; the API route when the DB is off or {@code storage.location.source=API}. */
    static boolean useDb(StorageConfig cfg) {
        String source = cfg.locationSource() == null ? "AUTO" : cfg.locationSource().trim().toUpperCase();
        return switch (source) {
            case "API" -> false;
            case "DB" -> true;
            default -> DbAvailability.isAvailable();
        };
    }

    /** Pure mapping of a validation result to the STORAGE check outcome (public-in-package for unit tests). */
    static AttachmentCheckResult toCheck(StorageValidationResult r, GeneratedFile expected) {
        String detail = r.getStatus() + (r.getSafeErrorMessage() == null ? "" : ": " + r.getSafeErrorMessage());
        return switch (r.getStatus().kind()) {
            case PASS -> AttachmentCheckResult.pass(AttachmentCheck.STORAGE, expected.getSha256(), r.getActualSha256() == null
                    ? "object exists (" + r.getMode() + ")" : r.getActualSha256());
            case SKIP -> AttachmentCheckResult.skip(AttachmentCheck.STORAGE, detail);
            case FAIL -> AttachmentCheckResult.fail(AttachmentCheck.STORAGE, expected.getSha256(), r.getActualSha256(), detail);
            case ERROR -> AttachmentCheckResult.error(AttachmentCheck.STORAGE, detail);
        };
    }
}
