package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Fixture factory for Finance -> Ledger creation tests.
 */
public final class LedgerFixtureFactory {

    private LedgerFixtureFactory() {}

    private static final BiPredicate<LedgerScenarioType, String> SHOULD_RUN =
            (scenario, methodName) -> switch (methodName) {
                case "createLedger" -> scenario.kind() == ScenarioMeta.Kind.POSITIVE;
                case "createLedgerNegativeBoundary" ->
                        scenario.kind() == ScenarioMeta.Kind.NEGATIVE
                                || scenario.kind() == ScenarioMeta.Kind.BOUNDARY;
                default -> false;
            };

    public static List<LedgerScenarioType> scenariosFor(String testMethodName) {
        String scenarioFilter = System.getProperty("ledger.scenario");
        LedgerScenarioType resolved = (scenarioFilter != null && !scenarioFilter.isBlank())
                ? LedgerScenarioType.valueOf(scenarioFilter.trim().toUpperCase())
                : null;
        return Arrays.stream(LedgerScenarioType.values())
                .filter(s -> SHOULD_RUN.test(s, testMethodName))
                .filter(s -> resolved == null || s == resolved)
                .collect(Collectors.toList());
    }

    public static MergedFinanceLedgerData placeholder(LedgerScenarioType scenario) {
        String richTokens = "Kind:" + scenario.kind().name()
                + " | Cov:" + scenario.coverage().name()
                + " | Tabs:" + String.join(",", scenario.tabs());
        return MergedFinanceLedgerData.builder()
                .scenarioType(scenario)
                .masterTestData(new MasterTestData(richTokens, "Ledger Master", 0, "", scenario.name(), 1))
                .build();
    }
}
