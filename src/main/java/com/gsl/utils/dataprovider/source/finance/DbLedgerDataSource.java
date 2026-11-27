package com.gsl.utils.dataprovider.source.finance;

import com.gsl.database.DatabaseManager;
import com.gsl.database.DbQueryBuffer;
import com.gsl.database.dao.adm.AdmCityDao;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.LedgerFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.LedgerLiveDbRefs;
import com.gsl.utils.dataprovider.fixture.master.LedgerScenarioType;
import com.gsl.utils.dataprovider.source.TestDataSource;
import org.jdbi.v3.core.Jdbi;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Database data source for Finance -> Ledger master creation ({@code CreateLedger}).
 */
public class DbLedgerDataSource implements TestDataSource<MergedFinanceLedgerData> {

    @Override
    public List<MergedFinanceLedgerData> load(String testMethodName) {
        List<LedgerScenarioType> scenarios = LedgerFixtureFactory.scenariosFor(testMethodName);
        if (scenarios.isEmpty()) {
            Log.info("[DbLedgerDataSource] No Ledger scenarios matched method '{}' — returning empty list", testMethodName);
            return List.of();
        }
        return TestDataSource.stampInvocations(
                scenarios.stream().map(LedgerFixtureFactory::placeholder).collect(Collectors.toList()));
    }

    public static MergedFinanceLedgerData loadFreshForScenario(MergedFinanceLedgerData placeholder, String methodName) {
        LedgerScenarioType scenarioType = placeholder.getScenarioType();
        if (scenarioType == null) {
            scenarioType = LedgerScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
        }
        LedgerLiveDbRefs refs = fetchLiveDbRefs();
        MergedFinanceLedgerData freshData = scenarioType.loadData(refs);
        freshData.setDbGatheringLog(refs.getDbGatheringLog());
        freshData.setScenarioType(scenarioType);
        if (placeholder.getMasterTestData() != null) {
            freshData.setMasterTestData(placeholder.getMasterTestData());
        }
        return freshData;
    }

    public static LedgerLiveDbRefs fetchLiveDbRefs() {
        LedgerLiveDbRefs.LedgerLiveDbRefsBuilder refs = LedgerLiveDbRefs.builder();
        List<String> logs = new ArrayList<>();
        DbQueryBuffer.start();
        try {
            Jdbi jdbi = DatabaseManager.getJdbi();
            // Leaf-node group check per FinAccGrpDao
            String groupName = jdbi.withHandle(h -> h.createQuery(
                    "SELECT g.grpname FROM fingrp g WHERE g.ext = 'N' "
                            + "AND NOT EXISTS (SELECT 1 FROM fingrp c WHERE c.parcode = g.grpcode) "
                            + "ORDER BY g.grpcode LIMIT 1")
                    .mapTo(String.class).findOne()
                    .orElseThrow(() -> new IllegalStateException("No active leaf Account Group found in fingrp")));
            refs.groupName(groupName.trim());
            logs.add("Selected Leaf Account Group: " + groupName.trim());

            String city = jdbi.onDemand(AdmCityDao.class).findFirstActiveCity().orElse("KOLKATA");
            refs.city(city.trim());
            logs.add("Selected City: " + city.trim());

            String siteName = jdbi.withHandle(h -> h.createQuery(
                    "SELECT name FROM admsite WHERE ext = 'N' ORDER BY code LIMIT 1")
                    .mapTo(String.class).findOne().orElse(null));
            if (siteName != null) {
                refs.siteName(siteName.trim());
                logs.add("Selected Applicable Site: " + siteName.trim());
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to query live DB refs for Ledger: " + e.getMessage(), e);
        } finally {
            List<String> sql = DbQueryBuffer.flush();
            if (sql != null && !sql.isEmpty()) {
                logs.addAll(sql);
            }
        }
        LedgerLiveDbRefs built = refs.build();
        built.setDbGatheringLog(logs);
        return built;
    }
}
