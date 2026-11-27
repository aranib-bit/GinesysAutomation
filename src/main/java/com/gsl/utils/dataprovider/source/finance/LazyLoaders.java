package com.gsl.utils.dataprovider.source.finance;

import com.gsl.aspects.DataLoadScope;
import com.gsl.config.ConfigFactory;
import com.gsl.enums.TestDataSourceMode;

import java.util.function.Supplier;

/**
 * Test-time routing of a Create placeholder to its data source by {@code testdata.source}: {@code API} resolves through the Api source,
 * everything else through the DB resolution that already existed. The single copy of that choice for AP, AR and GV
 * ({@code ApVoucherLazyLoader}, {@code ArVoucherLazyLoader}, {@code GeneralVoucherLazyLoader} are typed entry points over it). The load
 * runs inside a {@link DataLoadScope} so the logging aspect does not paint a data shortfall as a red FAIL.
 */
public final class LazyLoaders {

    private LazyLoaders() {}

    /** True when {@code testdata.source=API}. */
    public static boolean apiMode() {
        return TestDataSourceMode.from(ConfigFactory.getConfig().testDataSource()) == TestDataSourceMode.API;
    }

    /**
     * Runs {@code api} in API mode, {@code db} otherwise, inside a {@link DataLoadScope}. In API mode every API call of the load is also schema-validated
     * ({@link com.gsl.api.validator.schema.SchemaValidationLog}); the findings get their own "Schema Validation (API data gathering)" step right after the load,
     * and a blocking finding (validation.api.level) fails the test there. Not started when a test already collects (the AP API test does its own).
     */
    public static <T> T route(Supplier<T> api, Supplier<T> db) {
        if (!apiMode()) {
            return DataLoadScope.run(db);
        }
        boolean validate = com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.API)
                && com.gsl.reports.ExtentManager.hasTest() && !com.gsl.api.validator.schema.SchemaValidationLog.isActive();
        if (validate) com.gsl.api.validator.schema.SchemaValidationLog.begin();
        try {
            T loaded = DataLoadScope.run(api);
            if (validate) reportGatheringValidation();
            return loaded;
        } finally {
            if (validate) com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    private static void reportGatheringValidation() {
        if (com.gsl.api.validator.schema.SchemaValidationLog.results().isEmpty()) return;
        com.gsl.reports.StepExecutor.step("Schema Validation (API data gathering)", () -> {
            java.util.Map<String, String> context = new java.util.LinkedHashMap<>();
            context.put("Phase", "test data gathering through the API, before the UI steps");
            com.gsl.reports.SchemaValidationReporter.render(context);
            java.util.List<String> failures = com.gsl.api.validator.schema.SchemaValidationLog.blockingFailures();
            if (!failures.isEmpty()) {
                throw new AssertionError("Schema validation failed: " + String.join(" | ", failures));
            }
        });
    }
}
