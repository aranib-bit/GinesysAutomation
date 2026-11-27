package com.gsl.attachment.validation;

import lombok.Value;

/** Outcome of one check: expected vs actual, never file contents or secrets. */
@Value
public class AttachmentCheckResult {

    public enum Status { PASS, FAIL, SKIP, ERROR }

    AttachmentCheck check;
    Status status;
    String expected;
    String actual;
    String detail;

    public static AttachmentCheckResult pass(AttachmentCheck c, String expected, String actual) {
        return new AttachmentCheckResult(c, Status.PASS, expected, actual, "");
    }

    public static AttachmentCheckResult fail(AttachmentCheck c, String expected, String actual, String detail) {
        return new AttachmentCheckResult(c, Status.FAIL, expected, actual, detail);
    }

    public static AttachmentCheckResult skip(AttachmentCheck c, String detail) {
        return new AttachmentCheckResult(c, Status.SKIP, "", "", detail);
    }

    /** Infrastructure problem (DB down, access denied) - distinct from a data mismatch. */
    public static AttachmentCheckResult error(AttachmentCheck c, String detail) {
        return new AttachmentCheckResult(c, Status.ERROR, "", "", detail);
    }

    /** PASS-or-FAIL helper for equality checks. */
    public static AttachmentCheckResult compare(AttachmentCheck c, String expected, String actual, String what) {
        return java.util.Objects.equals(expected, actual)
                ? pass(c, expected, actual)
                : fail(c, expected, actual, what + " mismatch");
    }
}
