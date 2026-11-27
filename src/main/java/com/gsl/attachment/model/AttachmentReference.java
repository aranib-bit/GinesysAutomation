package com.gsl.attachment.model;

import lombok.Builder;
import lombok.Value;

/** What is needed to locate an uploaded attachment in a backend. Never holds secrets. */
@Value
@Builder
public class AttachmentReference {
    /** Document type key, e.g. AP_VOUCHER. */
    String documentType;
    /** Saved document number shown in the UI after Save. */
    String documentNumber;
    /** Backend owner key of the document (admattached_files.entry_code; vouchers: vchcode). */
    String entryCode;
    /** Optional expected admattached_files.entry_type; null = not asserted (recorded only). */
    String entryType;
    /** File name as uploaded / shown in the attachment list. */
    String fileName;
    /** Optional explicit storage mode; null means "resolve from configuration". */
    AttachmentStorageMode storageMode;
}
