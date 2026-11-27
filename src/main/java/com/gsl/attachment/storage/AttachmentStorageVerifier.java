package com.gsl.attachment.storage;

import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.model.AttachmentStorageMode;
import com.gsl.attachment.validation.AttachmentCheckResult;
import com.gsl.file.model.GeneratedFile;

/** Read-only verification that an uploaded attachment was persisted. Never writes to the backend. */
public interface AttachmentStorageVerifier {

    AttachmentStorageMode mode();

    /** Returns STORAGE check outcomes; infra failures return ERROR, mismatches return FAIL. */
    AttachmentCheckResult verify(AttachmentReference reference, GeneratedFile expected);
}
