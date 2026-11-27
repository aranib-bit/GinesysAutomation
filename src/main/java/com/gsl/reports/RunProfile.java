package com.gsl.reports;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.enums.TestDataSourceMode;
import com.gsl.enums.TestType;
import com.gsl.validation.ValidationSwitches;

import java.util.ArrayList;
import java.util.List;

/**
 * One-line, per-test description of HOW a test ran, shown at the top of every test in the Extent report so a reader never
 * has to infer it from node names. It keeps three different things apart, because they are independent:
 * <ul>
 *   <li><b>Data source</b> ({@code testdata.source}: EXCEL, DB or API): where the scenario data was gathered from. It says
 *       nothing about how the test runs.</li>
 *   <li><b>Run mode</b>: how the test performs its actions: UI (browser), API (WEBAPI or PUBLICAPI), mobile, or multi-context.</li>
 *   <li><b>Validation switches on</b>: which validation areas (UI, API, DB) are switched on for the run. "On" means enabled,
 *       not that this particular flow performed a check in that area (an AP Create flow has no API checks today).</li>
 * </ul>
 * Pure logic over plain inputs, so it is unit-testable; {@link #current} gathers the live values.
 */
public final class RunProfile {

    private RunProfile() {}

    /**
     * Run mode from the test class's superclass chain, which is authoritative (it decides what the test really does), then from
     * {@code @FrameworkAnnotation(type, platform)} for a non-default type. Matching is by simple class name because the test base
     * classes live in the test source tree, which main code cannot reference. Anything else is reported as UI, which is what every
     * test without a more specific base class is.
     */
    public static String runMode(Class<?> testClass, FrameworkAnnotation fa) {
        for (Class<?> c = testClass; c != null && c != Object.class; c = c.getSuperclass()) {
            switch (c.getSimpleName()) {
                case "MultiContextTest": return "Multi-context (UI + API in one test)";
                case "MobileTest":       return "Mobile (Appium)";
                case "PublicApiTest":    return "API: PUBLICAPI";
                case "WebApiTest":       return "API: WEBAPI";
                case "APITest":          return "API: WEBAPI (default platform)";
                case "WebTest":          return "UI (browser)";
                default: break;
            }
        }
        if (fa != null && fa.type() != TestType.WEB) {
            return fa.type() == TestType.API ? "API: " + fa.platform() : fa.type().name();
        }
        return "UI (browser)";
    }

    /** Names of the validation areas that are switched on, in UI, API, DB order; empty when all are off. */
    public static List<String> validationAreasOn(boolean ui, boolean api, boolean db) {
        List<String> on = new ArrayList<>(3);
        if (ui)  on.add("UI");
        if (api) on.add("API");
        if (db)  on.add("DB");
        return on;
    }

    /** Formats the three parts into the single line shown in the report. */
    public static String format(String dataSource, String runMode, List<String> validationOn) {
        // An API run has no browser, so UI validation cannot happen whatever the switch says: say so instead of listing UI as if it ran.
        boolean api = runMode != null && runMode.startsWith("API");
        List<String> shown = api ? validationOn.stream().filter(a -> !a.equals("UI")).toList() : validationOn;
        return "Run profile | Data source: " + dataSource
                + " | Run mode: " + runMode
                + " | Validation switches on: " + (shown.isEmpty() ? "none" : String.join(", ", shown))
                + (api ? " (UI: n/a, no browser)" : "");
    }

    /** The line for the test that is starting now, from the live configuration. Never throws: a reporting problem must not fail a test. */
    public static String current(Class<?> testClass, FrameworkAnnotation fa) {
        String source;
        try {
            source = TestDataSourceMode.from(com.gsl.config.ConfigFactory.getConfig().testDataSource()).name();
        } catch (Exception e) {
            source = "unknown";
        }
        List<String> on;
        try {
            on = validationAreasOn(ValidationSwitches.run(ValidationSwitches.Area.UI),
                    ValidationSwitches.run(ValidationSwitches.Area.API),
                    ValidationSwitches.run(ValidationSwitches.Area.DB));
        } catch (Exception e) {
            on = List.of();
        }
        return format(source, runMode(testClass, fa), on);
    }
}
