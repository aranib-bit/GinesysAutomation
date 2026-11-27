package com.gsl.attachment.model;

/** Where an attachment's bytes/metadata are persisted. Never inferred from a URL pattern. */
public enum AttachmentStorageMode {
    /** Metadata (and, if present, bytes) in the application database table admattached_files. */
    DB_TABLE,
    /** Bytes in an Azure Blob container (verifier not implemented yet). */
    AZURE_BLOB
}
