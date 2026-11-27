package com.gsl.utils.dataprovider.source.finance;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.dto.MergedSubLedgerEmployeeData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerEmployeeFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerEmployeeScenarioType;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.source.SubLedgerDbRefResolver;
import com.gsl.utils.dataprovider.source.TestDataSource;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Database data source for Finance Sub Ledger - Employees master creation ({@code CreateSubLedgerEmployee}).
 */
public class DbSubLedgerEmployeeDataSource implements TestDataSource<MergedSubLedgerEmployeeData> {

    @Override
    public List<MergedSubLedgerEmployeeData> load(String testMethodName) {
        List<SubLedgerEmployeeScenarioType> scenarios = SubLedgerEmployeeFixtureFactory.scenariosFor(testMethodName);
        if (scenarios.isEmpty()) {
            Log.info("[DbSubLedgerEmployeeDataSource] No scenarios matched method '{}' — returning empty list", testMethodName);
            return List.of();
        }
        Log.info("[DbSubLedgerEmployeeDataSource] Emitting {} placeholders for testMethod: {}", scenarios.size(), testMethodName);
        return TestDataSource.stampInvocations(
                scenarios.stream().map(SubLedgerEmployeeFixtureFactory::placeholder).collect(Collectors.toList()));
    }

    public static MergedSubLedgerEmployeeData loadFreshForScenario(MergedSubLedgerEmployeeData placeholder, String methodName) {
        SubLedgerEmployeeScenarioType scenarioType = placeholder.getScenarioType();
        if (scenarioType == null) {
            scenarioType = SubLedgerEmployeeScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
        }
        Log.info("[DB] loadFreshForScenario (Sub Ledger Employee): scenario={}, method={}", scenarioType, methodName);
        SubLedgerLiveDbRefs refs = fetchLiveDbRefs();
        MergedSubLedgerEmployeeData freshData = scenarioType.loadData(refs);
        freshData.setDbGatheringLog(refs.getDbGatheringLog());
        freshData.setScenarioType(scenarioType);
        if (placeholder.getMasterTestData() != null) {
            freshData.setMasterTestData(placeholder.getMasterTestData());
        }
        return freshData;
    }

    public static SubLedgerLiveDbRefs fetchLiveDbRefs() {
        return SubLedgerDbRefResolver.fetchFor(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
    }
}
