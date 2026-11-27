package com.gsl.utils.dataprovider.source.finance;

import com.gsl.api.client.LedgerApiClient;
import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.core.ApiSessionFactory;
import com.gsl.api.model.ledger.AccountGroupTreeNode;
import com.gsl.api.model.ledger.SiteLookupResult;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.LedgerLiveDbRefs;
import com.gsl.utils.dataprovider.fixture.master.LedgerScenarioType;
import com.gsl.utils.dataprovider.source.TestDataSource;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code testdata.source=API} data source for Finance -> Ledger creation ({@code CreateLedger}).
 *
 * <p>Uses the same two-phase placeholder pattern as {@link ApiGeneralVoucherDataSource}:
 * {@link #load} emits pure in-memory placeholders, and {@link #loadFreshForScenario} resolves live
 * reference masters via {@link LedgerApiClient} ({@code /FinGroup/GetAccountGrpTree},
 * {@code /Shared/GetSitesForFinanceLookup}, {@code /Shared/GetCityLookup},
 * {@code /Shared/GetTDSSourceLookup}) without touching the database.
 */
public class ApiLedgerDataSource implements TestDataSource<MergedFinanceLedgerData> {

    private final DbLedgerDataSource placeholderSource = new DbLedgerDataSource();

    @Override
    public List<MergedFinanceLedgerData> load(String testMethodName) {
        return placeholderSource.load(testMethodName);
    }

    public static MergedFinanceLedgerData loadFreshForScenario(
            MergedFinanceLedgerData placeholder, String methodName) {
        LedgerScenarioType scenarioType = placeholder.getScenarioType();
        if (scenarioType == null) {
            scenarioType = LedgerScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
        }
        Log.info("[API] loadFreshForScenario (Ledger): scenario={}, method={}", scenarioType, methodName);
        final LedgerScenarioType resolvedScenario = scenarioType;
        return ApiSessionFactory.withWebApiSession(session -> resolve(session, placeholder, resolvedScenario));
    }

    private static MergedFinanceLedgerData resolve(
            ApiSessionBundle session, MergedFinanceLedgerData placeholder, LedgerScenarioType scenarioType) {
        LedgerApiClient client = session.getLedgerApiClient();
        List<String> logs = new ArrayList<>();

        // 1. Leaf Account Group via GET /FinGroup/GetAccountGrpTree
        String groupName = null;
        List<AccountGroupTreeNode> tree = client.fetchAccountGroupTree();
        for (AccountGroupTreeNode root : tree) {
            for (AccountGroupTreeNode node : root.flatten()) {
                if (node.isLeafByTree() && node.getName() != null && !node.getName().isBlank()) {
                    groupName = node.getName().trim();
                    break;
                }
            }
            if (groupName != null) break;
        }
        if (groupName == null) {
            throw new IllegalStateException("[ApiLedgerDataSource] No leaf Account Group returned by /FinGroup/GetAccountGrpTree");
        }
        logs.add("[API] Selected Leaf Account Group: " + groupName);

        // 2. City via POST /Shared/GetCityLookup
        String city = client.fetchFirstCityName();
        if (city != null) {
            logs.add("[API] Selected City: " + city);
        }

        // 3. Applicable Site via POST /Shared/GetSitesForFinanceLookup
        String siteName = null;
        List<SiteLookupResult> sites = client.fetchSitesForFinanceLookup();
        if (sites != null && !sites.isEmpty() && sites.get(0).getName() != null) {
            siteName = sites.get(0).getName().trim();
            logs.add("[API] Selected Applicable Site: " + siteName);
        }

        // 4. Optional TDS Source via POST /Shared/GetTDSSourceLookup
        String tdsSource = null;
        try {
            tdsSource = client.fetchFirstTdsSourceName();
            if (tdsSource != null) {
                logs.add("[API] Selected TDS Source: " + tdsSource);
            }
        } catch (Exception ignored) {
            // Optional when environment has no TDS source configured
        }

        LedgerLiveDbRefs refs = LedgerLiveDbRefs.builder()
                .groupName(groupName)
                .city(city)
                .siteName(siteName)
                .tdsSource(tdsSource)
                .dbGatheringLog(logs)
                .build();

        MergedFinanceLedgerData freshData = scenarioType.loadData(refs);
        freshData.setDbGatheringLog(logs);
        freshData.setScenarioType(scenarioType);
        if (placeholder.getMasterTestData() != null) {
            freshData.setMasterTestData(placeholder.getMasterTestData());
        }
        return freshData;
    }
}
