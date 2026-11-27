package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSubLedgerEmployeeData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Fixture factory generating {@link MergedSubLedgerEmployeeData} placeholders for DB-mode tests.
 * Gated by {@link #SHOULD_RUN} using {@link ScenarioMeta} metadata.
 */
public final class SubLedgerEmployeeFixtureFactory {

    private SubLedgerEmployeeFixtureFactory() {}

    private static final BiPredicate<SubLedgerEmployeeScenarioType, String> SHOULD_RUN =
            (scenario, methodName) -> switch (methodName) {
                case "createSubLedgerEmployee" ->
                        scenario.kind() == ScenarioMeta.Kind.POSITIVE;

                case "createSubLedgerEmployeeNegativeBoundary" ->
                        scenario.kind() == ScenarioMeta.Kind.NEGATIVE
                                || scenario.kind() == ScenarioMeta.Kind.BOUNDARY;

                default -> false;
            };

    public static List<SubLedgerEmployeeScenarioType> scenariosFor(String testMethodName) {
        String scenarioFilter = System.getProperty("subledger.employee.scenario");
        String kindFilter = System.getProperty("fw.kind");
        String coverageFilter = System.getProperty("fw.coverage");
        SubLedgerEmployeeScenarioType resolved = (scenarioFilter != null && !scenarioFilter.isBlank())
                ? SubLedgerEmployeeScenarioType.fromNameOrAlias(scenarioFilter)
                : null;

        return Arrays.stream(SubLedgerEmployeeScenarioType.values())
                .filter(s -> SHOULD_RUN.test(s, testMethodName))
                .filter(s -> resolved == null || s == resolved)
                .filter(s -> kindFilter == null || kindFilter.isBlank()
                        || s.kind().name().equalsIgnoreCase(kindFilter.trim()))
                .filter(s -> coverageFilter == null || coverageFilter.isBlank()
                        || s.coverage().name().equalsIgnoreCase(coverageFilter.trim()))
                .collect(Collectors.toList());
    }

    public static MergedSubLedgerEmployeeData placeholder(SubLedgerEmployeeScenarioType scenario) {
        String richTokens = "Kind:" + scenario.kind().name()
                + " | Cov:" + scenario.coverage().name()
                + " | Tabs:" + String.join(",", scenario.tabs());
        return MergedSubLedgerEmployeeData.builder()
                .scenarioType(scenario)
                .masterTestData(new MasterTestData(richTokens, "Sub Ledger - Employees Master", 0, "", scenario.name(), 1))
                .build();
    }
}
