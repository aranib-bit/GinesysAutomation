package com.gsl.validation;

import com.gsl.config.ConfigFactory;
import com.gsl.config.FrameworkConfig;
import com.gsl.config.ReportConfig;
import com.gsl.database.DbAvailability;

/**
 * Two flag layers per validation area (UI / API / DB):
 * <ul>
 *   <li>{@code validation.<area>.enabled} — the validation <em>runs</em>; no skips it entirely (saves time, accepts the risk);</li>
 *   <li>{@code report.validation.<area>.enabled} — the report shows full detail; no shows only failures and known issues.</li>
 * </ul>
 * Framework no forces the report to {@link Mode#OFF}. DB additionally requires {@code db.available=yes}.
 */
public final class ValidationSwitches {

    public enum Area { UI, API, DB }

    /** OFF = not run, nothing reported; FAILURES_ONLY = run, report only failed/known-issue rows; FULL = run, report everything. */
    public enum Mode { OFF, FAILURES_ONLY, FULL }

    private ValidationSwitches() {}

    public static boolean run(Area area) {
        return mode(area) != Mode.OFF;
    }

    /**
     * {@code validation.audit.enabled}: whether the dedicated audit-trail checks run (default yes). Audit checks that sit
     * inside a combined DB snapshot comparison are not separable and keep following {@code validation.db.enabled}.
     */
    public static boolean auditEnabled() {
        return flag(ConfigFactory.getConfig().validationAuditEnabled(), "validation.audit.enabled");
    }

    /**
     * True for an audit-only run: {@code -Dfw.feature=AUDIT} and nothing else. Such a run keeps the audit checks and skips the
     * UI validation and the non-audit API/DB checks, so the few AUDIT-tagged tests finish quickly.
     */
    public static boolean auditOnly() {
        try {
            return auditOnly(com.gsl.execution.config.TestExecutionConfigFactory.fromSystemProperties().features());
        } catch (IllegalArgumentException invalidFwValue) {
            return false;   // the interceptor reports invalid fw.* values; never let this probe break a validation call
        }
    }

    /** Pure rule behind {@link #auditOnly()}, separated for unit testing. */
    public static boolean auditOnly(java.util.Set<com.gsl.enums.AppFeature> requestedFeatures) {
        return requestedFeatures.equals(java.util.Set.of(com.gsl.enums.AppFeature.AUDIT));
    }

    /** For a non-audit validation step: true (and a SKIP is reported) when this is an audit-only run — the step should return. */
    public static boolean skipNonAudit() {
        if (!auditOnly()) return false;
        com.gsl.reports.ExtentLogger.skip("Skipped — audit-only run (-Dfw.feature=AUDIT): only the audit checks run");
        return true;
    }

    /** {@code validation.api.level}: which failed API schema/contract checks fail the test (default {@link ApiValidationLevel#BLOCKING}, everything). */
    public static ApiValidationLevel apiLevel() {
        return ApiValidationLevel.parse(ConfigFactory.getConfig().validationApiLevel());
    }

    public static Mode mode(Area area) {
        FrameworkConfig c = ConfigFactory.getConfig();
        ReportConfig r = ConfigFactory.getReportConfig();
        boolean run;
        boolean detail;
        switch (area) {
            case UI -> { run = flag(c.validationUiEnabled(), "validation.ui.enabled") && !auditOnly(); detail = flag(r.validationUiDetail(), "report.validation.ui.enabled"); }
            case API -> { run = flag(c.validationApiEnabled(), "validation.api.enabled"); detail = flag(r.validationApiDetail(), "report.validation.api.enabled"); }
            default -> {
                run = flag(c.validationDbEnabled(), "validation.db.enabled") && DbAvailability.isAvailable();
                detail = flag(r.validationDbDetail(), "report.validation.db.enabled");
            }
        }
        return mode(run, detail);
    }

    /** Pure resolution rule, separated for unit testing. */
    public static Mode mode(boolean frameworkRun, boolean reportDetail) {
        if (!frameworkRun) return Mode.OFF;
        return reportDetail ? Mode.FULL : Mode.FAILURES_ONLY;
    }

    private static boolean flag(String raw, String key) {
        try {
            return DbAvailability.parseFlag(raw);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(key + "='" + raw + "' is invalid — expected yes or no");
        }
    }
}
