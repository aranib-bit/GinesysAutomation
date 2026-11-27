package com.gsl.infrastructure.storage.result;

import lombok.Builder;
import lombok.Value;

/**
 * Provider-neutral outcome of one object validation. A field that was not checked stays null (never a fabricated pass); {@code safeErrorMessage} has
 * been through {@link SecretRedactor}. Immutable, so it can be handed to reporting and assertion code freely.
 */
@Value
@Builder(toBuilder = true)
public class StorageValidationResult {
    String attachmentId;
    String providerName;
    String profileName;
    String namespace;
    String objectKey;
    String mode;

    boolean namespaceAccessible;
    boolean objectExists;
    boolean pathMatches;
    boolean sizeMatches;
    boolean downloadSuccessful;
    /** True only when an independent expected SHA-256 existed AND was compared. */
    boolean checksumVerified;
    boolean checksumMatches;
    boolean formatChecked;
    boolean formatValid;

    Long expectedSize;
    Long storageReportedSize;
    Long downloadedSize;
    String expectedSha256;
    String actualSha256;
    String contentType;
    String entityTag;

    StorageValidationStatus status;
    String safeErrorMessage;
    int attempts;
    long durationMillis;

    public boolean passed() {
        return status == StorageValidationStatus.PASSED;
    }
}
