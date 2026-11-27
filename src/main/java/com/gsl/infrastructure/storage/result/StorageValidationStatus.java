package com.gsl.infrastructure.storage.result;

/**
 * Provider-neutral outcome of an object validation. {@link Kind} tells a reporting layer whether the outcome is a verified PASS, a genuine
 * mismatch (the object is wrong: FAIL), an infrastructure problem (credentials, network, configuration: ERROR) or "could not be verified" (SKIP) - so
 * an authentication failure is never reported as a missing or corrupt file, and an unverifiable checksum is never reported as a pass.
 */
public enum StorageValidationStatus {
    PASSED(Kind.PASS),
    STORAGE_VALIDATION_DISABLED(Kind.SKIP),
    PROFILE_NOT_FOUND(Kind.ERROR),
    PROVIDER_NOT_REGISTERED(Kind.ERROR),
    CONTAINER_OR_BUCKET_NOT_FOUND(Kind.FAIL),
    OBJECT_NOT_FOUND(Kind.FAIL),
    PATH_MISMATCH(Kind.FAIL),
    METADATA_NOT_FOUND(Kind.FAIL),
    /** No database and no API route could tell where the object is: skipped, never guessed. */
    LOCATION_NOT_RESOLVABLE(Kind.SKIP),
    SIZE_MISMATCH(Kind.FAIL),
    DOWNLOAD_FAILED(Kind.ERROR),
    DOWNLOAD_INCOMPLETE(Kind.FAIL),
    CHECKSUM_MISMATCH(Kind.FAIL),
    INTEGRITY_NOT_VERIFIABLE(Kind.SKIP),
    FORMAT_VALIDATION_FAILED(Kind.FAIL),
    AUTHENTICATION_FAILED(Kind.ERROR),
    AUTHORIZATION_FAILED(Kind.ERROR),
    CONNECTION_FAILED(Kind.ERROR),
    TIMEOUT(Kind.ERROR),
    CONFIGURATION_ERROR(Kind.ERROR),
    UNKNOWN_STORAGE_ERROR(Kind.ERROR);

    public enum Kind { PASS, FAIL, ERROR, SKIP }

    private final Kind kind;

    StorageValidationStatus(Kind kind) {
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** Only these are worth retrying inside the deadline: the network or the service had a transient problem. */
    public boolean isTransient() {
        return this == CONNECTION_FAILED || this == TIMEOUT;
    }
}
