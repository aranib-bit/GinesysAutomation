package com.gsl.infrastructure.storage.path;

/** Logical kind of stored attachment; the physical container / bucket for each comes from the active profile, never from code. */
public enum AttachmentStorageCategory {
    DOCUMENT_FINAL("document"),
    DOCUMENT_TEMP("temporary-document"),
    DATA_IMPORT("data-import");

    private final String strategyName;

    AttachmentStorageCategory(String strategyName) {
        this.strategyName = strategyName;
    }

    /** Name of the path strategy (the {@code storage.profile.<p>.path.<name>.*} group) that resolves this category. */
    public String strategyName() {
        return strategyName;
    }
}
