package com.gsl.infrastructure.storage.attachment;

import com.gsl.infrastructure.storage.path.AttachmentStorageCategory;
import lombok.Builder;
import lombok.Value;

/**
 * The ERP's persisted record of one attachment, as far as the real schema carries it (target abstraction: a field the database does not have stays
 * null). The ERP record is the source for the identifiers and the stored key; the test's own file is the source for the expected size and SHA-256.
 */
@Value
@Builder(toBuilder = true)
public class AttachmentMetadata {
    String attachmentId;
    String enterpriseId;
    String instanceId;
    String entryType;
    String entryCode;
    /** The ERP-persisted timestamp segment (never derived from the test machine's clock). */
    String timestamp;
    String fileName;
    String contentType;
    Long fileSize;
    @Builder.Default
    AttachmentStorageCategory category = AttachmentStorageCategory.DOCUMENT_FINAL;
    String storedNamespace;
    /** The complete key as the ERP stored it (for admattached_files: the {@code filename} column). */
    String storedObjectKey;
    String storedChecksum;
    String storedChecksumAlgorithm;
    String importId;
    String importType;
}
