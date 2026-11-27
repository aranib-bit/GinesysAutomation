package com.gsl.config;

import org.aeonbits.owner.Config;

/**
 * Core framework settings read from {@code config.properties} — application URL, environment
 * name, DB-mode login credentials, global timeouts, and the handful of app-wide behavioral
 * defaults ({@link #testDataSource()}, {@link #gridMultiSortMaxColumns()}) that don't belong in
 * a more specific config interface. Obtained via {@link ConfigFactory#getConfig()}; {@code
 * com.tests.BaseTest} holds one shared instance for all test subclasses.
 */
@Config.LoadPolicy(Config.LoadType.MERGE)
@Config.Sources({
        "system:properties",
        "file:${user.dir}/src/test/resources/env/${env}/secrets.local.properties",
        "file:${user.dir}/src/test/resources/env/${env}/config.properties",
        "file:${user.dir}/src/test/resources/config/config.properties"
})
public interface FrameworkConfig extends Config {

    /** Default explicit-wait timeout (seconds) used across {@code WaitUtils}' expected-condition waits. */
    long timeout();

    /** Base URL of the application under test. */
    String url();

    /** Environment name (e.g. local/staging/prod), used for report metadata and environment-specific branching. */
    @DefaultValue("local")
    String env();

    /** Max time (seconds) allowed for an item-scan/lookup operation before timing out. */
    long itemscanmaxtimeout();

    /** EXCEL | DB | API — where scenario data comes from. See {@link com.gsl.enums.TestDataSourceMode}. */
    @Key("testdata.source")
    @DefaultValue("EXCEL")
    String testDataSource();

    /** yes | no — whether the database may be used in this environment at all (explicit, never probed).
     *  {@code yes} keeps today's behaviour; {@code no} makes every DB call fail fast with
     *  {@code DbAvailability.DbDisabledException}. See {@link com.gsl.database.DbAvailability}. */
    @Key("db.available")
    @DefaultValue("yes")
    String dbAvailable();

    /** API | SKIP — with {@code db.available=no}: run the API/audit equivalents of DB validation (default)
     *  or skip DB-derived validation (reported SKIPPED, never passed). */
    @Key("validation.nodb.mode")
    @DefaultValue("API")
    String validationNoDbMode();

    /** yes | no — whether UI validation runs at all. See {@link com.gsl.validation.ValidationSwitches}. */
    @Key("validation.ui.enabled")
    @DefaultValue("yes")
    String validationUiEnabled();

    /** yes | no — whether API validation runs at all. */
    @Key("validation.api.enabled")
    @DefaultValue("yes")
    String validationApiEnabled();

    /** BLOCKING | STAGED | REPORT_ONLY — how hard a failed API schema/contract check bites; default BLOCKING (everything fails the test).
     *  See {@link com.gsl.validation.ApiValidationLevel}. */
    @Key("validation.api.level")
    @DefaultValue("BLOCKING")
    String validationApiLevel();

    /**
     * How many rows of an API-mode test (the WebAPI twins) run at once. Each running test holds one WEBAPI login, and its data gathering may take a second,
     * so {@code com.gsl.listeners.ApiParallelismListener} clamps this to half the WEBAPI users the pool has; default 4.
     */
    @Key("api.parallel.threads")
    @DefaultValue("4")
    int apiParallelThreads();

    /**
     * Comma-separated usernames to leave out of the {@code UserPool} for this run (case-insensitive), e.g. a login whose password in UsersList.xlsx is
     * wrong. Default empty. Override per run: {@code -Duserpool.excluded.usernames=abarman}.
     */
    @Key("userpool.excluded.usernames")
    @DefaultValue("")
    String userPoolExcludedUsernames();

    /**
     * Re-run filter for the data-driven API twins: comma-separated {@code <testMethod>:<invocationIndex>} entries (the index is the row's
     * {@code invocationIndex} in the report, e.g. {@code createArVoucherViaApi:9}). Empty = every row. Override per run: {@code -Dapi.rows=...}.
     */
    @Key("api.rows")
    @DefaultValue("")
    String apiRows();

    /** yes | no — whether DB validation runs at all (forced to no when {@code db.available=no}). */
    @Key("validation.db.enabled")
    @DefaultValue("yes")
    String validationDbEnabled();

    /** yes | no — whether the dedicated audit-trail checks (API/DB "Audit Validation" steps) run; default yes keeps today's behaviour.
     *  See {@link com.gsl.validation.ValidationSwitches#auditEnabled()}. */
    @Key("validation.audit.enabled")
    @DefaultValue("yes")
    String validationAuditEnabled();

    /** Seconds to wait for the audit rows an action wrote to become visible through the Audit API. */
    @Key("audit.api.wait.seconds")
    @DefaultValue("15")
    int auditApiWaitSeconds();

    /** App login username used in DB mode (must match hrdemp.abbre in the database). */
    @Key("appusername")
    String username();

    /** App login password used in DB mode. */
    @Key("apppassword")
    String password();

    /** Maximum number of columns this app's ExtJS grids allow in a multi-column sort at once —
     *  confirmed live (2026-08-28) that clicking a new column beyond this cap changes the
     *  existing sort ordering. Application-wide default; a module whose grid supports a
     *  different limit should pass its own value directly to
     *  {@code GridColumnMenu.sortByPriority(List, int)} rather than expecting an override here —
     *  see that method's Javadoc. */
    @Key("grid.multisort.max.columns")
    @DefaultValue("3")
    int gridMultiSortMaxColumns();
}
