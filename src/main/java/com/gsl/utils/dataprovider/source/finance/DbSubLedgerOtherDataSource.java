package com.gsl.utils.dataprovider.source.finance;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.dto.MergedSubLedgerOtherData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerOtherFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerOtherScenarioType;
import com.gsl.utils.dataprovider.source.SubLedgerDbRefResolver;
import com.gsl.utils.dataprovider.source.TestDataSource;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Database data source for Finance Sub Ledger - Others master creation ({@code CreateSubLedgerOther}).
 */
public class DbSubLedgerOtherDataSource implements TestDataSource<MergedSubLedgerOtherData> {

    @Override
    public List<MergedSubLedgerOtherData> load(String testMethodName) {
        List<SubLedgerOtherScenarioType> scenarios = SubLedgerOtherFixtureFactory.scenariosFor(testMethodName);
        if (scenarios.isEmpty()) {
            Log.info("[DbSubLedgerOtherDataSource] No scenarios matched method '{}' — returning empty list", testMethodName);
            return List.of();
        }
        Log.info("[DbSubLedgerOtherDataSource] Emitting {} placeholders for testMethod: {}", scenarios.size(), testMethodName);
        return TestDataSource.stampInvocations(
                scenarios.stream().map(SubLedgerOtherFixtureFactory::placeholder).collect(Collectors.toList()));
    }

    public static MergedSubLedgerOtherData loadFreshForScenario(MergedSubLedgerOtherData placeholder, String methodName) {
        SubLedgerOtherScenarioType scenarioType = placeholder.getScenarioType();
        if (scenarioType == null) {
            scenarioType = SubLedgerOtherScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
        }
        Log.info("[DB] loadFreshForScenario (Sub Ledger Other): scenario={}, method={}", scenarioType, methodName);
        SubLedgerLiveDbRefs refs = fetchLiveDbRefs();
        MergedSubLedgerOtherData freshData = scenarioType.loadData(refs);
        freshData.setDbGatheringLog(refs.getDbGatheringLog());
        freshData.setScenarioType(scenarioType);
        if (placeholder.getMasterTestData() != null) {
            freshData.setMasterTestData(placeholder.getMasterTestData());
        }
        return freshData;
    }

    public static SubLedgerLiveDbRefs fetchLiveDbRefs() {
        return SubLedgerDbRefResolver.fetchFor(SubLedgerDomain.SUB_LEDGER_OTHER);
    }
}
