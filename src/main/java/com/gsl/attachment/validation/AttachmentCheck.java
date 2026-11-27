package com.gsl.attachment.validation;

/** Independently selectable validation stages. */
public enum AttachmentCheck {
    UI,
    METADATA,
    DOWNLOAD,
    INTEGRITY,
    STORAGE
}
