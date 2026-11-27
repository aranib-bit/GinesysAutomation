package com.gsl.validation;

/**
 * {@code validation.api.level} — how hard an API (schema/contract) validation failure bites. Independent of {@code validation.api.enabled}
 * (does it run at all) and {@code report.validation.api.enabled} (how much the report shows).
 *
 * <p>Every check is classed by its author as {@link Severity#CORE} (envelope, structure, required fields and types of the calls the test
 * depends on) or {@link Severity#DETAIL} (item-level fields and enum value sets that were only observed, not specified). The level decides
 * which classes fail the test; failed checks are always reported either way.
 */
public enum ApiValidationLevel {

    /** Everything blocking (default): any failed check, CORE or DETAIL, fails the test. */
    BLOCKING,
    /** CORE failures fail the test; DETAIL failures are reported as warnings only. */
    STAGED,
    /** Nothing fails the test; every failed check is reported as a warning. */
    REPORT_ONLY;

    /** How important a single check is — chosen where the rule is defined, not at run time. */
    public enum Severity { CORE, DETAIL }

    /** True when a failed check of this severity must fail the test at this level. */
    public boolean blocks(Severity severity) {
        return switch (this) {
            case BLOCKING -> true;
            case STAGED -> severity == Severity.CORE;
            case REPORT_ONLY -> false;
        };
    }

    /** Parses the configured text (case-insensitive; blank = the default {@link #BLOCKING}); an unknown value is a configuration error, never silently relaxed. */
    public static ApiValidationLevel parse(String raw) {
        if (raw == null || raw.isBlank()) return BLOCKING;
        try {
            return valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("validation.api.level='" + raw + "' is invalid - expected BLOCKING, STAGED or REPORT_ONLY");
        }
    }
}
