package com.gsl.infrastructure.storage.attachment;

import com.gsl.file.model.GeneratedFile;

/**
 * Size and SHA-256 of the file as it was BEFORE upload - the only independent baseline for an integrity check. Immutable and test-scoped (it is
 * built from the invocation's own {@code GeneratedFile}); never held in a static field. If the ERP transforms, compresses or encrypts uploads the
 * fingerprint must describe the transformed representation.
 */
public record UploadArtifactFingerprint(String fileName, long size, String sha256, String contentType) {

    public static UploadArtifactFingerprint from(GeneratedFile file) {
        return new UploadArtifactFingerprint(file.getFileName(), file.getSizeInBytes(), file.getSha256(),
                file.getFormat() == null ? null : file.getFormat().getExtension());
    }
}
