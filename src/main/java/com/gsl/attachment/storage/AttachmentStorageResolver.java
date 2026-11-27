package com.gsl.attachment.storage;

import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.model.AttachmentStorageMode;
import com.gsl.attachment.validation.AttachmentCheck;
import com.gsl.attachment.validation.AttachmentCheckResult;
import com.gsl.file.model.GeneratedFile;

import java.util.EnumMap;
import java.util.Map;

/**
 * Picks the verifier from the reference's explicit mode, else the configured default.
 * An unregistered mode (e.g. AZURE_BLOB today) yields SKIP "not configured", never a false PASS.
 */
public class AttachmentStorageResolver {

    private final Map<AttachmentStorageMode, AttachmentStorageVerifier> verifiers =
            new EnumMap<>(AttachmentStorageMode.class);
    private final AttachmentStorageMode defaultMode;

    public AttachmentStorageResolver(AttachmentStorageMode defaultMode) {
        this.defaultMode = defaultMode;
    }

    public AttachmentStorageResolver register(AttachmentStorageVerifier verifier) {
        verifiers.put(verifier.mode(), verifier);
        return this;
    }

    public AttachmentCheckResult verify(AttachmentReference ref, GeneratedFile expected) {
        AttachmentStorageMode mode = ref.getStorageMode() != null ? ref.getStorageMode() : defaultMode;
        AttachmentStorageVerifier v = verifiers.get(mode);
        if (v == null) {
            return AttachmentCheckResult.skip(AttachmentCheck.STORAGE,
                    "No storage verifier registered for " + mode);
        }
        return v.verify(ref, expected);
    }
}
