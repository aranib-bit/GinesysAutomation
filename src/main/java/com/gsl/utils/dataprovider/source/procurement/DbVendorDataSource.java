package com.gsl.utils.dataprovider.source.procurement;

import com.gsl.database.DatabaseManager;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.fixture.master.VendorFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.VendorScenarioType;
import com.gsl.utils.dataprovider.source.TestDataSource;
import org.jdbi.v3.core.Jdbi;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Database data source for Procurement Vendor Master creation
 * ({@code CreateVendor}),
 * mirroring
 * {@link com.gsl.utils.dataprovider.source.finance.DbApVoucherDataSource}.
 *
 * <p>
 * <b>Lazy placeholder pattern:</b> {@link #load} emits lightweight placeholder
 * objects
 * (one per applicable {@link VendorScenarioType} constant). Each placeholder
 * carries the
 * {@code scenarioType}. At test execution time, {@link #loadFreshForScenario}
 * queries live
 * database master tables ({@code admcls}, {@code fingl}, {@code admcmptax},
 * {@code fintradegrp},
 * {@code purtermmain}, {@code admcity}) to generate guaranteed-valid, isolated
 * test data.
 */
public class DbVendorDataSource implements TestDataSource<MergedProcurementVendorData> {

        @Override
        public List<MergedProcurementVendorData> load(String testMethodName) {
                List<VendorScenarioType> scenarios = VendorFixtureFactory.scenariosFor(testMethodName);
                if (scenarios.isEmpty()) {
                        Log.info("[DbVendorDataSource] No Vendor scenarios matched method '{}' — returning empty list",
                                        testMethodName);
                        return List.of();
                }

                Log.info("[DbVendorDataSource] Emitting {} placeholders for testMethod: {}", scenarios.size(),
                                testMethodName);
                List<MergedProcurementVendorData> placeholders = scenarios.stream()
                                .map(VendorFixtureFactory::placeholder)
                                .collect(Collectors.toList());

                return TestDataSource.stampInvocations(placeholders);
        }

        /**
         * Resolves live DB reference masters and populates the fresh
         * {@link MergedProcurementVendorData}
         * for the requested placeholder scenario.
         *
         * @param placeholder thin placeholder object emitted by {@link #load}
         * @param methodName  the test method name
         * @return fully populated test data instance
         */
        public static MergedProcurementVendorData loadFreshForScenario(
                        MergedProcurementVendorData placeholder, String methodName) {

                VendorScenarioType scenarioType = placeholder.getScenarioType();
                if (scenarioType == null) {
                        scenarioType = VendorScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
                }

                Log.info("[DB] loadFreshForScenario: scenario={}, method={}", scenarioType, methodName);

                SubLedgerLiveDbRefs refs = fetchLiveDbRefs();
                MergedProcurementVendorData freshData = scenarioType.loadData(refs);
                freshData.setDbGatheringLog(refs.getDbGatheringLog());
                freshData.setScenarioType(scenarioType);
                if (placeholder.getMasterTestData() != null) {
                        freshData.setMasterTestData(placeholder.getMasterTestData());
                }
                return freshData;
        }

        /**
         * Queries active database records to compose reference values for Sub-Ledger
         * generation.
         * Falls back safely to default reference values if DB is unreachable.
         */
        public static SubLedgerLiveDbRefs fetchLiveDbRefs() {
                SubLedgerLiveDbRefs.SubLedgerLiveDbRefsBuilder refsBuilder = SubLedgerLiveDbRefs.builder();
                List<String> logs = new ArrayList<>();
                com.gsl.database.DbQueryBuffer.start();

                try {
                        Jdbi jdbi = DatabaseManager.getJdbi();

                        // 1. Resolve active Supplier class (admcls.clstype = 'S')
                        String className = jdbi.onDemand(com.gsl.database.dao.adm.AdmClsDao.class)
                                        .findFirstActiveClsNameByClsType("S")
                                        .orElseThrow(() -> new IllegalStateException("No active Supplier classification found in admcls for clstype='S'"));
                        refsBuilder.className(className);
                        logs.add("Selected Supplier Class: " + className);

                        // 2. Resolve active Creditor GL (fingl)
                        String arLedger = jdbi.onDemand(com.gsl.database.dao.finance.FinGlDao.class)
                                        .findFirstActiveCreditorGlName()
                                        .orElseThrow(() -> new IllegalStateException("No active Sundry Creditor GL found in fingl (type='L', costapp='N', srctype='R', ext='N')"));
                        refsBuilder.arApLedgerName(arLedger);
                        logs.add("Selected AR Ledger: " + arLedger);

                        // 3. Resolve Tax Region (admcmptax)
                        String taxRegion = jdbi.onDemand(com.gsl.database.dao.adm.AdmCmpTaxDao.class)
                                        .findFirstActiveTaxRegion()
                                        .orElseThrow(() -> new IllegalStateException("No active Tax Region found in admcmptax"));
                        refsBuilder.taxRegion(taxRegion);
                        logs.add("Selected Tax Region: " + taxRegion);

                        // 4. Resolve Trade Group (fintradegrp)
                        String tradeGroup = jdbi.onDemand(com.gsl.database.dao.finance.FinTradeGrpDao.class)
                                        .findFirstActiveTradeGroup()
                                        .orElseThrow(() -> new IllegalStateException("No active Trade Group found in fintradegrp"));
                        refsBuilder.tradeGroup(tradeGroup);
                        logs.add("Selected Trade Group: " + tradeGroup);

                        // 5. Resolve Purchase Term (purtermmain)
                        String purchaseTerm = jdbi.onDemand(com.gsl.database.dao.finance.PurTermMainDao.class)
                                        .findFirstActivePurchaseTerm()
                                        .orElseThrow(() -> new IllegalStateException("No active Purchase Term found in purtermmain"));
                        refsBuilder.purchaseTerm(purchaseTerm);
                        logs.add("Selected Purchase Term: " + purchaseTerm);

                        // 6. Resolve City (admcity)
                        String city = jdbi.onDemand(com.gsl.database.dao.adm.AdmCityDao.class)
                                        .findFirstActiveCity()
                                        .orElseThrow(() -> new IllegalStateException("No active City found in admcity"));
                        refsBuilder.city(city);
                        logs.add("Selected City: " + city);

                        // 7. Resolve Purchase Ledger (fingl)
                        String purchaseLedger = jdbi.onDemand(com.gsl.database.dao.finance.FinGlDao.class)
                                        .findFirstActivePurchaseGlName()
                                        .orElseThrow(() -> new IllegalStateException("No active Purchase GL found in fingl"));
                        refsBuilder.purchaseGlName(purchaseLedger);
                        logs.add("Selected Purchase Ledger: " + purchaseLedger);

                        // 8. Resolve an existing Vendor ID for duplicate scenario
                        String existingSlid = jdbi.onDemand(com.gsl.database.dao.finance.FinSlDao.class)
                                        .findFirstActiveSlid()
                                        .orElse(null);
                        if (existingSlid != null) {
                                refsBuilder.existingSlid(existingSlid.trim());
                                logs.add("Selected Existing Vendor ID (for duplicate tests): "
                                                + existingSlid.trim());
                        }

                        // 9. Resolve optional active Transporter (admcls.clstype = 'T')
                        String transporterName = jdbi.withHandle(h -> h.createQuery(
                                        "SELECT s.slname FROM finsl s JOIN admcls c ON c.clscode = s.clscode "
                                                        + "WHERE c.clstype = 'T' AND s.ext = 'N' ORDER BY s.slcode LIMIT 1")
                                        .mapTo(String.class).findOne().orElse(null));
                        if (transporterName != null) {
                                refsBuilder.transporterName(transporterName.trim());
                                logs.add("Selected Transporter: " + transporterName.trim());
                        }

                        // 10. Resolve active PO Currency (admcurrency)
                        String poCurrency = jdbi.withHandle(h -> h.createQuery(
                                        "SELECT name FROM admcurrency ORDER BY 1 LIMIT 1")
                                        .mapTo(String.class).findOne().orElse("Rupees"));
                        refsBuilder.poCurrency(poCurrency.trim());
                        logs.add("Selected PO Currency: " + poCurrency.trim());

                        // 11. Resolve Purchase Return Ledger (fingl)
                        String purchaseReturnGl = jdbi.withHandle(h -> h.createQuery(
                                        "SELECT glname FROM fingl WHERE ext = 'N' AND type = 'E' "
                                                        + "AND (UPPER(glname) LIKE '%PURCHASE%' OR UPPER(glname) LIKE '%RETURN%') "
                                                        + "ORDER BY glcode LIMIT 1")
                                        .mapTo(String.class).findOne().orElse(purchaseLedger));
                        refsBuilder.purchaseReturnGlName(purchaseReturnGl.trim());
                        logs.add("Selected Purchase Return Ledger: " + purchaseReturnGl.trim());

                        // 12. Resolve optional active Agent (admcls.clstype = 'A')
                        String agentName = jdbi.withHandle(h -> h.createQuery(
                                        "SELECT s.slname FROM finsl s JOIN admcls c ON c.clscode = s.clscode "
                                                        + "WHERE c.clstype = 'A' AND s.ext = 'N' ORDER BY s.slcode LIMIT 1")
                                        .mapTo(String.class).findOne().orElse(null));
                        if (agentName != null) {
                                refsBuilder.agentName(agentName.trim());
                                logs.add("Selected Agent: " + agentName.trim());
                        }

                } catch (IllegalStateException e) {
                        Log.error("[DbVendorDataSource] Missing mandatory master reference in DB: {}", e.getMessage());
                        throw e;
                } catch (Exception e) {
                        Log.error("[DbVendorDataSource] Database error while querying live DB references: {}", e.getMessage(), e);
                        throw new IllegalStateException("Failed to query live DB references for Vendor: " + e.getMessage(), e);
                } finally {
                        List<String> capturedSql = com.gsl.database.DbQueryBuffer.flush();
                        if (capturedSql != null && !capturedSql.isEmpty()) {
                                logs.addAll(capturedSql);
                        }
                }

                SubLedgerLiveDbRefs refs = refsBuilder.build();
                refs.setDbGatheringLog(logs);
                return refs;
        }
}
