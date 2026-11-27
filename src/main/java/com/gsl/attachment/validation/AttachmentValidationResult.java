package com.gsl.attachment.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Aggregated per-check results for one attachment operation. */
public final class AttachmentValidationResult {

    private final List<AttachmentCheckResult> results = new ArrayList<>();

    public AttachmentValidationResult add(AttachmentCheckResult r) {
        results.add(r);
        return this;
    }

    public List<AttachmentCheckResult> results() {
        return Collections.unmodifiableList(results);
    }

    /** Passed = no FAIL and no ERROR (SKIP does not fail the run but is never reported as PASS). */
    public boolean passed() {
        return results.stream().noneMatch(r ->
                r.getStatus() == AttachmentCheckResult.Status.FAIL
                        || r.getStatus() == AttachmentCheckResult.Status.ERROR);
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        for (AttachmentCheckResult r : results) {
            sb.append(r.getCheck()).append('=').append(r.getStatus());
            if (r.getStatus() != AttachmentCheckResult.Status.PASS) {
                sb.append(" (expected=").append(r.getExpected()).append(", actual=").append(r.getActual())
                  .append(", ").append(r.getDetail()).append(')');
            }
            sb.append("; ");
        }
        return sb.toString().trim();
    }
}
