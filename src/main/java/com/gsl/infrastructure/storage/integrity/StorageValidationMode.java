package com.gsl.infrastructure.storage.integrity;

/** How deep an object check goes (and therefore what it costs in bandwidth and requests). */
public enum StorageValidationMode {
    /** The exact object exists. */
    EXISTS_ONLY,
    /** Exists + size (+ content type / timestamps as provider metadata). One cheap metadata request. */
    METADATA,
    /** Metadata + complete streamed read + byte count + SHA-256 against the pre-upload fingerprint. */
    FULL_INTEGRITY,
    /** Full integrity + a parser/decoder for the file type. */
    FORMAT_VALIDATION;

    public boolean readsContent() {
        return this == FULL_INTEGRITY || this == FORMAT_VALIDATION;
    }

    public static StorageValidationMode parse(String text) {
        if (text == null || text.isBlank()) return FULL_INTEGRITY;
        return valueOf(text.trim().toUpperCase());
    }
}
