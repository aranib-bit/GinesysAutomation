package com.gsl.infrastructure.storage.result;

/**
 * Base of the provider-neutral storage failures. Adapters translate SDK exceptions into one of the subclasses; the message must already be safe to
 * log (no URL with a signature, no key, no connection string) - use {@code SecretRedactor} when building it.
 */
public class StorageException extends RuntimeException {

    private final StorageValidationStatus status;

    public StorageException(StorageValidationStatus status, String safeMessage, Throwable cause) {
        super(safeMessage, cause);
        this.status = status;
    }

    public StorageException(StorageValidationStatus status, String safeMessage) {
        this(status, safeMessage, null);
    }

    public StorageValidationStatus status() {
        return status;
    }

    /** A confirmed missing object (HTTP 404 with sufficient permission to know). */
    public static class NotFound extends StorageException {
        public NotFound(String safeMessage) {
            super(StorageValidationStatus.OBJECT_NOT_FOUND, safeMessage);
        }
    }

    /** The namespace (container / bucket) is missing or not visible. */
    public static class NamespaceNotFound extends StorageException {
        public NamespaceNotFound(String safeMessage) {
            super(StorageValidationStatus.CONTAINER_OR_BUCKET_NOT_FOUND, safeMessage);
        }
    }

    /** Credentials missing, wrong or expired (401). Never "object missing". */
    public static class Authentication extends StorageException {
        public Authentication(String safeMessage, Throwable cause) {
            super(StorageValidationStatus.AUTHENTICATION_FAILED, safeMessage, cause);
        }
    }

    /** The identity is known but not allowed (403). Never "object missing". */
    public static class Authorization extends StorageException {
        public Authorization(String safeMessage, Throwable cause) {
            super(StorageValidationStatus.AUTHORIZATION_FAILED, safeMessage, cause);
        }
    }

    /** A transient network / service problem; the only kind worth retrying. */
    public static class Connection extends StorageException {
        public Connection(String safeMessage, Throwable cause) {
            super(StorageValidationStatus.CONNECTION_FAILED, safeMessage, cause);
        }
    }

    public static class Timeout extends StorageException {
        public Timeout(String safeMessage, Throwable cause) {
            super(StorageValidationStatus.TIMEOUT, safeMessage, cause);
        }
    }

    /** Bad or missing configuration (unknown profile, namespace not mapped, provider not registered). */
    public static class Configuration extends StorageException {
        public Configuration(StorageValidationStatus status, String safeMessage) {
            super(status, safeMessage);
        }
    }
}
