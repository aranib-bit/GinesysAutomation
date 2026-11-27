package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSalesChannelData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Fixture factory generating {@link MergedSalesChannelData} placeholders for DB-mode tests.
 * Gated by {@link #SHOULD_RUN} using {@link ScenarioMeta} metadata.
 */
public final class ChannelFixtureFactory {

    private ChannelFixtureFactory() {}

    private static final BiPredicate<ChannelScenarioType, String> SHOULD_RUN =
            (scenario, methodName) -> switch (methodName) {
                case "createChannel" ->
                        scenario.kind() == ScenarioMeta.Kind.POSITIVE;

                case "createChannelNegativeBoundary" ->
                        scenario.kind() == ScenarioMeta.Kind.NEGATIVE
                                || scenario.kind() == ScenarioMeta.Kind.BOUNDARY;

                default -> false;
            };

    public static List<ChannelScenarioType> scenariosFor(String testMethodName) {
        String scenarioFilter = System.getProperty("channel.scenario");
        String kindFilter = System.getProperty("fw.kind");
        String coverageFilter = System.getProperty("fw.coverage");
        ChannelScenarioType resolved = (scenarioFilter != null && !scenarioFilter.isBlank())
                ? ChannelScenarioType.fromNameOrAlias(scenarioFilter)
                : null;

        return Arrays.stream(ChannelScenarioType.values())
                .filter(s -> SHOULD_RUN.test(s, testMethodName))
                .filter(s -> resolved == null || s == resolved)
                .filter(s -> kindFilter == null || kindFilter.isBlank()
                        || s.kind().name().equalsIgnoreCase(kindFilter.trim()))
                .filter(s -> coverageFilter == null || coverageFilter.isBlank()
                        || s.coverage().name().equalsIgnoreCase(coverageFilter.trim()))
                .collect(Collectors.toList());
    }

    public static MergedSalesChannelData placeholder(ChannelScenarioType scenario) {
        String richTokens = "Kind:" + scenario.kind().name()
                + " | Cov:" + scenario.coverage().name()
                + " | Tabs:" + String.join(",", scenario.tabs());
        return MergedSalesChannelData.builder()
                .scenarioType(scenario)
                .masterTestData(new MasterTestData(richTokens, "Channel Master", 0, "", scenario.name(), 1))
                .build();
    }
}
