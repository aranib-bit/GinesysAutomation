package com.gsl.api.validator.schema;

import com.gsl.validation.ApiValidationLevel.Severity;

/** The outcome of one {@link SchemaRule} on one response/request: PASS, FAIL (blocking at the configured level) or WARN (failed but not blocking). */
public record SchemaCheck(String path, String checkType, String expected, String actual, Status status, Severity severity) {

    /** EXPECTED: a difference on a request that was spoiled on purpose (a refusal scenario) - shown, never counted as a failure. */
    public enum Status { PASS, EXPECTED, WARN, FAIL }

    public boolean failedAny() {
        return status != Status.PASS;
    }
}
