package com.gsl.infrastructure.storage.attachment;

import java.util.List;

/**
 * Read-only access to the ERP's attachment records. The cloud adapters never query ERP tables - this repository (JDBI, in the existing data-access
 * style) is the only place that knows the ERP schema.
 */
public interface AttachmentMetadataRepository {

    /** Every attachment recorded for a document (entry code = the document header code, e.g. {@code finvchmain.vchcode}), newest first. */
    List<AttachmentMetadata> findByEntryCode(String entryCode);
}
