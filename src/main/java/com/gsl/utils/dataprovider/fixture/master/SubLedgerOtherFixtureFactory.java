package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSubLedgerOtherData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Fixture factory generating {@link MergedSubLedgerOtherData} placeholders for DB-mode tests.
 * Gated by {@link #SHOULD_RUN} using {@link ScenarioMeta} metadata.
 */
public final class SubLedgerOtherFixtureFactory {

    private SubLedgerOtherFixtureFactory() {}

    private static final BiPredicate<SubLedgerOtherScenarioType, String> SHOULD_RUN =
            (scenario, methodName) -> switch (methodName) {
                case "createSubLedgerOther" ->
                        scenario.kind() == ScenarioMeta.Kind.POSITIVE;

                case "createSubLedgerOtherNegativeBoundary" ->
                        scenario.kind() == ScenarioMeta.Kind.NEGATIVE
                                || scenario.kind() == ScenarioMeta.Kind.BOUNDARY;

                default -> false;
            };

    public static List<SubLedgerOtherScenarioType> scenariosFor(String testMethodName) {
        String scenarioFilter = System.getProperty("subledger.other.scenario");
        String kindFilter = System.getProperty("fw.kind");
        String coverageFilter = System.getProperty("fw.coverage");
        SubLedgerOtherScenarioType resolved = (scenarioFilter != null && !scenarioFilter.isBlank())
                ? SubLedgerOtherScenarioType.fromNameOrAlias(scenarioFilter)
                : null;

        return Arrays.stream(SubLedgerOtherScenarioType.values())
                .filter(s -> SHOULD_RUN.test(s, testMethodName))
                .filter(s -> resolved == null || s == resolved)
                .filter(s -> kindFilter == null || kindFilter.isBlank()
                        || s.kind().name().equalsIgnoreCase(kindFilter.trim()))
                .filter(s -> coverageFilter == null || coverageFilter.isBlank()
                        || s.coverage().name().equalsIgnoreCase(coverageFilter.trim()))
                .collect(Collectors.toList());
    }

    public static MergedSubLedgerOtherData placeholder(SubLedgerOtherScenarioType scenario) {
        String richTokens = "Kind:" + scenario.kind().name()
                + " | Cov:" + scenario.coverage().name()
                + " | Tabs:" + String.join(",", scenario.tabs());
        return MergedSubLedgerOtherData.builder()
                .scenarioType(scenario)
                .masterTestData(new MasterTestData(richTokens, "Sub Ledger - Others Master", 0, "", scenario.name(), 1))
                .build();
    }
}
