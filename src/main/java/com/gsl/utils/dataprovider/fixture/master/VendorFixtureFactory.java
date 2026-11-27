package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Fixture factory generating {@link MergedProcurementVendorData} placeholders for DB-mode tests.
 * Gated by {@link #SHOULD_RUN} using {@link ScenarioMeta} metadata ({@code kind}, {@code coverage}, {@code tabs}).
 */
public final class VendorFixtureFactory {

    private VendorFixtureFactory() {}

    /**
     * Maps test method names to their applicable scenario types via {@link ScenarioMeta} metadata.
     * Explicit cases for every test method — avoids default catch-all and name().contains() hacks.
     */
    private static final BiPredicate<VendorScenarioType, String> SHOULD_RUN =
            (scenario, methodName) -> switch (methodName) {
                case "createVendor" ->
                        scenario.kind() == ScenarioMeta.Kind.POSITIVE
                                && !scenario.isConditionalRuleScenario();

                case "createVendorNegativeBoundary" ->
                        (scenario.kind() == ScenarioMeta.Kind.NEGATIVE
                                || scenario.kind() == ScenarioMeta.Kind.BOUNDARY
                                || scenario.kind() == ScenarioMeta.Kind.INLINE)
                                && !scenario.isConditionalRuleScenario();

                case "createVendorConditionalFields" ->
                        scenario.isConditionalRuleScenario();

                default -> false;
            };

    /**
     * Returns the ordered scenario types applicable to {@code testMethodName}.
     * Supports {@code -Dvendor.scenario=<NAME>} (canonical or legacy alias) plus {@code -Dfw.kind} / {@code -Dfw.coverage}.
     */
    public static List<VendorScenarioType> scenariosFor(String testMethodName) {
        String scenarioFilter = System.getProperty("vendor.scenario");
        String kindFilter = System.getProperty("fw.kind");
        String coverageFilter = System.getProperty("fw.coverage");
        VendorScenarioType resolvedScenario = (scenarioFilter != null && !scenarioFilter.isBlank())
                ? VendorScenarioType.fromNameOrAlias(scenarioFilter)
                : null;

        return Arrays.stream(VendorScenarioType.values())
                .filter(s -> SHOULD_RUN.test(s, testMethodName))
                .filter(s -> resolvedScenario == null || s == resolvedScenario)
                .filter(s -> kindFilter == null || kindFilter.isBlank()
                        || s.kind().name().equalsIgnoreCase(kindFilter.trim()))
                .filter(s -> coverageFilter == null || coverageFilter.isBlank()
                        || s.coverage().name().equalsIgnoreCase(coverageFilter.trim()))
                .collect(Collectors.toList());
    }

    /**
     * Creates a placeholder {@link MergedProcurementVendorData} holding the scenario constant
     * and structured rich-name tokens for early ExtentReport title/description rendering.
     */
    public static MergedProcurementVendorData placeholder(VendorScenarioType scenario) {
        MergedProcurementVendorData d = new MergedProcurementVendorData();
        d.setScenarioType(scenario);
        String richTokens = "Kind:" + scenario.kind().name()
                + " | Cov:" + scenario.coverage().name()
                + " | Tabs:" + String.join(",", scenario.tabs());
        d.setMasterTestData(new MasterTestData(richTokens, "Vendor Master", 0, "", scenario.name(), 1));
        return d;
    }
}
