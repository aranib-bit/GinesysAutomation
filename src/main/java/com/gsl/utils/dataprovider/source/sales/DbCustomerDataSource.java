package com.gsl.utils.dataprovider.source.sales;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.dto.MergedSalesCustomerData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.CustomerFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.CustomerScenarioType;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.source.SubLedgerDbRefResolver;
import com.gsl.utils.dataprovider.source.TestDataSource;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Database data source for Sales Customer Master creation ({@code CreateCustomer}).
 */
public class DbCustomerDataSource implements TestDataSource<MergedSalesCustomerData> {

    @Override
    public List<MergedSalesCustomerData> load(String testMethodName) {
        List<CustomerScenarioType> scenarios = CustomerFixtureFactory.scenariosFor(testMethodName);
        if (scenarios.isEmpty()) {
            Log.info("[DbCustomerDataSource] No Customer scenarios matched method '{}' — returning empty list", testMethodName);
            return List.of();
        }
        Log.info("[DbCustomerDataSource] Emitting {} placeholders for testMethod: {}", scenarios.size(), testMethodName);
        return TestDataSource.stampInvocations(
                scenarios.stream().map(CustomerFixtureFactory::placeholder).collect(Collectors.toList()));
    }

    public static MergedSalesCustomerData loadFreshForScenario(MergedSalesCustomerData placeholder, String methodName) {
        CustomerScenarioType scenarioType = placeholder.getScenarioType();
        if (scenarioType == null) {
            scenarioType = CustomerScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
        }
        Log.info("[DB] loadFreshForScenario (Customer): scenario={}, method={}", scenarioType, methodName);
        SubLedgerLiveDbRefs refs = fetchLiveDbRefs();
        MergedSalesCustomerData freshData = scenarioType.loadData(refs);
        freshData.setDbGatheringLog(refs.getDbGatheringLog());
        freshData.setScenarioType(scenarioType);
        if (placeholder.getMasterTestData() != null) {
            freshData.setMasterTestData(placeholder.getMasterTestData());
        }
        return freshData;
    }

    public static SubLedgerLiveDbRefs fetchLiveDbRefs() {
        return SubLedgerDbRefResolver.fetchFor(SubLedgerDomain.CUSTOMER);
    }
}
