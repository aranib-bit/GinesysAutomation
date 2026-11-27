package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSalesCustomerData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Fixture factory generating {@link MergedSalesCustomerData} placeholders for DB-mode tests.
 * Gated by {@link #SHOULD_RUN} using {@link ScenarioMeta} metadata.
 */
public final class CustomerFixtureFactory {

    private CustomerFixtureFactory() {}

    private static final BiPredicate<CustomerScenarioType, String> SHOULD_RUN =
            (scenario, methodName) -> switch (methodName) {
                case "createCustomer" ->
                        scenario.kind() == ScenarioMeta.Kind.POSITIVE;

                case "createCustomerNegativeBoundary" ->
                        scenario.kind() == ScenarioMeta.Kind.NEGATIVE
                                || scenario.kind() == ScenarioMeta.Kind.BOUNDARY;

                default -> false;
            };

    public static List<CustomerScenarioType> scenariosFor(String testMethodName) {
        String scenarioFilter = System.getProperty("customer.scenario");
        String kindFilter = System.getProperty("fw.kind");
        String coverageFilter = System.getProperty("fw.coverage");
        CustomerScenarioType resolved = (scenarioFilter != null && !scenarioFilter.isBlank())
                ? CustomerScenarioType.fromNameOrAlias(scenarioFilter)
                : null;

        return Arrays.stream(CustomerScenarioType.values())
                .filter(s -> SHOULD_RUN.test(s, testMethodName))
                .filter(s -> resolved == null || s == resolved)
                .filter(s -> kindFilter == null || kindFilter.isBlank()
                        || s.kind().name().equalsIgnoreCase(kindFilter.trim()))
                .filter(s -> coverageFilter == null || coverageFilter.isBlank()
                        || s.coverage().name().equalsIgnoreCase(coverageFilter.trim()))
                .collect(Collectors.toList());
    }

    public static MergedSalesCustomerData placeholder(CustomerScenarioType scenario) {
        String richTokens = "Kind:" + scenario.kind().name()
                + " | Cov:" + scenario.coverage().name()
                + " | Tabs:" + String.join(",", scenario.tabs());
        return MergedSalesCustomerData.builder()
                .scenarioType(scenario)
                .masterTestData(new MasterTestData(richTokens, "Customer Master", 0, "", scenario.name(), 1))
                .build();
    }
}
