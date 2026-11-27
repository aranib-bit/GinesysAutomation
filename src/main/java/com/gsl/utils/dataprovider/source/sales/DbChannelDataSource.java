package com.gsl.utils.dataprovider.source.sales;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.dto.MergedSalesChannelData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.ChannelFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.ChannelScenarioType;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.source.SubLedgerDbRefResolver;
import com.gsl.utils.dataprovider.source.TestDataSource;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Database data source for Sales Channel Master creation ({@code CreateChannel}).
 */
public class DbChannelDataSource implements TestDataSource<MergedSalesChannelData> {

    @Override
    public List<MergedSalesChannelData> load(String testMethodName) {
        List<ChannelScenarioType> scenarios = ChannelFixtureFactory.scenariosFor(testMethodName);
        if (scenarios.isEmpty()) {
            Log.info("[DbChannelDataSource] No Channel scenarios matched method '{}' — returning empty list", testMethodName);
            return List.of();
        }
        Log.info("[DbChannelDataSource] Emitting {} placeholders for testMethod: {}", scenarios.size(), testMethodName);
        return TestDataSource.stampInvocations(
                scenarios.stream().map(ChannelFixtureFactory::placeholder).collect(Collectors.toList()));
    }

    public static MergedSalesChannelData loadFreshForScenario(MergedSalesChannelData placeholder, String methodName) {
        ChannelScenarioType scenarioType = placeholder.getScenarioType();
        if (scenarioType == null) {
            scenarioType = ChannelScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
        }
        Log.info("[DB] loadFreshForScenario (Channel): scenario={}, method={}", scenarioType, methodName);
        SubLedgerLiveDbRefs refs = fetchLiveDbRefs();
        MergedSalesChannelData freshData = scenarioType.loadData(refs);
        freshData.setDbGatheringLog(refs.getDbGatheringLog());
        freshData.setScenarioType(scenarioType);
        if (placeholder.getMasterTestData() != null) {
            freshData.setMasterTestData(placeholder.getMasterTestData());
        }
        return freshData;
    }

    public static SubLedgerLiveDbRefs fetchLiveDbRefs() {
        return SubLedgerDbRefResolver.fetchFor(SubLedgerDomain.CHANNEL);
    }
}
