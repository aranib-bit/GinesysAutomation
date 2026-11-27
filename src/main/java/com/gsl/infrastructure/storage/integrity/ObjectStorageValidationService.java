package com.gsl.infrastructure.storage.integrity;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.api.StorageObjectMetadata;
import com.gsl.infrastructure.storage.attachment.UploadArtifactFingerprint;
import com.gsl.infrastructure.storage.factory.StorageClientManager;
import com.gsl.infrastructure.storage.result.SecretRedactor;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationResult;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

import java.io.InputStream;
import java.util.List;

/**
 * Checks one object through the active provider and reports a provider-neutral {@link StorageValidationResult}. Knows nothing about Azure or AWS.
 * Each failure kind keeps its own status (missing, wrong size, truncated, checksum mismatch, not verifiable, authentication, authorization, network,
 * configuration); only transient network/timeout failures are retried, inside an overall deadline; the object is read once for byte count AND hash.
 */
public final class ObjectStorageValidationService {

    /** Tunables (from {@code StorageConfig}); the plain constructor values are the blueprint defaults. */
    public record Settings(StorageValidationMode mode, int timeoutSeconds, int retryCount, long retryIntervalMillis,
                           boolean verifySourceChecksum) {
        public static Settings defaults() {
            return new Settings(StorageValidationMode.FULL_INTEGRITY, 60, 3, 1000, true);
        }
    }

    private final StorageClientManager clients;
    private final List<FileFormatValidator> formatValidators;

    public ObjectStorageValidationService(StorageClientManager clients, List<FileFormatValidator> formatValidators) {
        this.clients = clients;
        this.formatValidators = List.copyOf(formatValidators);
    }

    public ObjectStorageValidationService(StorageClientManager clients) {
        this(clients, List.of());
    }

    public StorageValidationResult validate(String attachmentId, StorageObjectLocation location, UploadArtifactFingerprint expected,
                                            Settings settings) {
        long started = System.nanoTime();
        long deadline = started + settings.timeoutSeconds() * 1_000_000_000L;
        StorageValidationResult.StorageValidationResultBuilder result = StorageValidationResult.builder()
                .attachmentId(attachmentId).profileName(location.profileName()).namespace(location.namespace())
                .objectKey(location.objectKey()).mode(settings.mode().name()).pathMatches(true)
                .expectedSize(expected == null ? null : expected.size())
                .expectedSha256(expected == null ? null : expected.sha256());

        int attempts = 0;
        StorageValidationStatus last = null;
        String lastMessage = null;
        while (true) {
            attempts++;
            try {
                ObjectStorageProvider provider = clients.getProvider(location.profileName());
                result.providerName(provider.getProviderName());
                StorageValidationResult done = attempt(provider, location, expected, settings, result.build().toBuilder());
                return finish(done, attempts, started);
            } catch (StorageException e) {
                last = e.status();
                lastMessage = SecretRedactor.redact(e.getMessage());
                boolean retry = last.isTransient() && attempts <= settings.retryCount() && System.nanoTime() < deadline;
                if (!retry) {
                    return finish(result.status(last).safeErrorMessage(lastMessage).namespaceAccessible(
                            last != StorageValidationStatus.CONTAINER_OR_BUCKET_NOT_FOUND
                                    && last != StorageValidationStatus.AUTHORIZATION_FAILED
                                    && last != StorageValidationStatus.AUTHENTICATION_FAILED).build(), attempts, started);
                }
                sleep(settings.retryIntervalMillis());
            }
        }
    }

    private StorageValidationResult attempt(ObjectStorageProvider provider, StorageObjectLocation location, UploadArtifactFingerprint expected,
                                            Settings settings, StorageValidationResult.StorageValidationResultBuilder r) {
        StorageObjectMetadata meta = provider.getMetadata(location);     // throws NotFound / Authentication / ... (translated by the adapter)
        r.namespaceAccessible(true).objectExists(true).storageReportedSize(meta.size()).contentType(meta.contentType())
                .entityTag(meta.entityTag());
        if (settings.mode() == StorageValidationMode.EXISTS_ONLY) {
            return r.sizeMatches(true).status(StorageValidationStatus.PASSED).build();
        }
        boolean sizeKnown = expected != null && expected.size() >= 0;
        boolean sizeOk = !sizeKnown || meta.size() == expected.size();
        r.sizeMatches(sizeOk);
        if (!sizeOk) {
            return r.status(StorageValidationStatus.SIZE_MISMATCH)
                    .safeErrorMessage("storage reports " + meta.size() + " bytes, the uploaded file had " + expected.size()).build();
        }
        if (!settings.mode().readsContent()) {
            return r.status(StorageValidationStatus.PASSED).build();
        }

        Sha256StreamHasher.Observation seen;
        try {
            InputStream in = provider.openStream(location);
            seen = Sha256StreamHasher.hash(in);
        } catch (Sha256StreamHasher.PartialReadException e) {
            StorageValidationStatus s = e.bytesRead() > 0 ? StorageValidationStatus.DOWNLOAD_INCOMPLETE : StorageValidationStatus.DOWNLOAD_FAILED;
            if (e.getCause() instanceof StorageException se) {
                if (se.status().isTransient()) throw se;                      // let the caller retry
                return r.status(se.status()).downloadedSize(e.bytesRead())    // authentication / authorization / ... keep their own status
                        .safeErrorMessage(SecretRedactor.redact(se.getMessage())).build();
            }
            return r.status(s).downloadedSize(e.bytesRead())
                    .safeErrorMessage(SecretRedactor.redact(s + ": " + e.getMessage())).build();
        }
        r.downloadSuccessful(true).downloadedSize(seen.bytes()).actualSha256(seen.sha256());
        if (seen.bytes() != meta.size()) {
            return r.status(StorageValidationStatus.DOWNLOAD_INCOMPLETE)
                    .safeErrorMessage("read " + seen.bytes() + " bytes but storage reports " + meta.size()).build();
        }
        if (sizeKnown && seen.bytes() != expected.size()) {
            return r.sizeMatches(false).status(StorageValidationStatus.SIZE_MISMATCH)
                    .safeErrorMessage("downloaded " + seen.bytes() + " bytes, the uploaded file had " + expected.size()).build();
        }
        boolean haveBaseline = settings.verifySourceChecksum() && expected != null && expected.sha256() != null && !expected.sha256().isBlank();
        if (!haveBaseline) {
            return r.checksumVerified(false).status(StorageValidationStatus.INTEGRITY_NOT_VERIFIABLE)
                    .safeErrorMessage("no independent source SHA-256 is available to compare with").build();
        }
        boolean same = expected.sha256().equalsIgnoreCase(seen.sha256());
        r.checksumVerified(true).checksumMatches(same);
        if (!same) {
            return r.status(StorageValidationStatus.CHECKSUM_MISMATCH).safeErrorMessage("downloaded SHA-256 differs from the uploaded file's").build();
        }
        if (settings.mode() == StorageValidationMode.FORMAT_VALIDATION) {
            return formatCheck(provider, location, expected, r);
        }
        return r.status(StorageValidationStatus.PASSED).build();
    }

    private StorageValidationResult formatCheck(ObjectStorageProvider provider, StorageObjectLocation location, UploadArtifactFingerprint expected,
                                                StorageValidationResult.StorageValidationResultBuilder r) {
        String name = expected.fileName();
        FileFormatValidator validator = formatValidators.stream().filter(v -> v.supports(name)).findFirst().orElse(null);
        if (validator == null) {
            return r.formatChecked(false).status(StorageValidationStatus.PASSED).build();
        }
        try (InputStream in = provider.openStream(location)) {
            String problem = validator.validate(in, name);
            r.formatChecked(true).formatValid(problem == null);
            return problem == null ? r.status(StorageValidationStatus.PASSED).build()
                    : r.status(StorageValidationStatus.FORMAT_VALIDATION_FAILED).safeErrorMessage(SecretRedactor.redact(problem)).build();
        } catch (java.io.IOException e) {
            return r.status(StorageValidationStatus.DOWNLOAD_FAILED).safeErrorMessage(SecretRedactor.redact(e.getMessage())).build();
        }
    }

    private static StorageValidationResult finish(StorageValidationResult r, int attempts, long startedNanos) {
        return r.toBuilder().attempts(attempts).durationMillis((System.nanoTime() - startedNanos) / 1_000_000).build();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(Math.max(0, millis));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
