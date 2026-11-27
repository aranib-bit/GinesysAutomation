package com.gsl.attachment.validation;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Immutable set of checks to run, with ready-made profiles. */
public final class AttachmentValidationPlan {

    public static final AttachmentValidationPlan BASIC_UPLOAD =
            new AttachmentValidationPlan(EnumSet.of(AttachmentCheck.UI));
    public static final AttachmentValidationPlan PERSISTENCE =
            new AttachmentValidationPlan(EnumSet.of(AttachmentCheck.UI, AttachmentCheck.METADATA,
                    AttachmentCheck.DOWNLOAD, AttachmentCheck.INTEGRITY));
    public static final AttachmentValidationPlan FULL_BACKEND =
            new AttachmentValidationPlan(EnumSet.allOf(AttachmentCheck.class));

    private final Set<AttachmentCheck> checks;

    public AttachmentValidationPlan(Set<AttachmentCheck> checks) {
        this.checks = Collections.unmodifiableSet(checks.isEmpty()
                ? EnumSet.noneOf(AttachmentCheck.class) : EnumSet.copyOf(checks));
    }

    public static AttachmentValidationPlan of(AttachmentCheck first, AttachmentCheck... rest) {
        return new AttachmentValidationPlan(EnumSet.of(first, rest));
    }

    /** Resolves a profile name from scenario data (case-insensitive); defaults to FULL_BACKEND. */
    public static AttachmentValidationPlan fromProfile(String profile) {
        if (profile == null || profile.isBlank()) {
            return FULL_BACKEND;
        }
        return switch (profile.trim().toUpperCase()) {
            case "BASIC_UPLOAD" -> BASIC_UPLOAD;
            case "PERSISTENCE" -> PERSISTENCE;
            case "FULL_BACKEND" -> FULL_BACKEND;
            default -> throw new IllegalArgumentException("Unknown attachment validation profile: " + profile);
        };
    }

    public boolean includes(AttachmentCheck check) {
        return checks.contains(check);
    }

    public Set<AttachmentCheck> checks() {
        return checks;
    }
}
