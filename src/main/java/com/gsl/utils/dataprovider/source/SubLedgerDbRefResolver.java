package com.gsl.utils.dataprovider.source;

import com.gsl.database.DatabaseManager;
import com.gsl.database.DbQueryBuffer;
import com.gsl.database.dao.adm.AdmCityDao;
import com.gsl.database.dao.adm.AdmClsDao;
import com.gsl.database.dao.adm.AdmCmpTaxDao;
import com.gsl.database.dao.finance.FinGlDao;
import com.gsl.database.dao.finance.FinSlDao;
import com.gsl.database.dao.finance.FinTradeGrpDao;
import com.gsl.database.dao.finance.PurTermMainDao;
import com.gsl.enums.SubLedgerDomain;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import org.jdbi.v3.core.Jdbi;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared live-DB reference resolver for all Sub-Ledger master data sources
 * (Vendor, Customer, Channel, Sub Ledger - Others, Sub Ledger - Employees).
 *
 * <p>Wraps JDBI lookups in {@link DbQueryBuffer#start()} / {@link DbQueryBuffer#flush()}
 * so {@code DbGatheringExtentLogger} renders both business resolution notes and
 * executed SQL queries inside the Extent Report.
 */
public final class SubLedgerDbRefResolver {

    private SubLedgerDbRefResolver() {}

    public static SubLedgerLiveDbRefs fetchFor(SubLedgerDomain domain) {
        SubLedgerLiveDbRefs.SubLedgerLiveDbRefsBuilder refsBuilder = SubLedgerLiveDbRefs.builder();
        List<String> logs = new ArrayList<>();
        DbQueryBuffer.start();

        try {
            Jdbi jdbi = DatabaseManager.getJdbi();
            String clsType = domain.getClsType();

            // 1. Classification (admcls.clstype)
            String className = jdbi.onDemand(AdmClsDao.class)
                    .findFirstActiveClsNameByClsType(clsType)
                    .orElseThrow(() -> new IllegalStateException(
                            "No active classification found in admcls for clstype='" + clsType + "'"));
            refsBuilder.className(className);
            logs.add("Selected " + domain.getDisplayName() + " Class: " + className);

            // 2. AR/AP or General Ledger (fingl)
            String arApLedger;
            if (domain == SubLedgerDomain.VENDOR
                    || domain == SubLedgerDomain.SUB_LEDGER_OTHER
                    || domain == SubLedgerDomain.SUB_LEDGER_EMPLOYEE) {
                arApLedger = jdbi.onDemand(FinGlDao.class)
                        .findFirstActiveCreditorGlName()
                        .orElseThrow(() -> new IllegalStateException("No active Creditor GL found in fingl"));
            } else if (domain == SubLedgerDomain.CUSTOMER || domain == SubLedgerDomain.CHANNEL) {
                arApLedger = jdbi.withHandle(h -> h.createQuery(
                        "SELECT glname FROM fingl WHERE costapp = 'N' AND srctype = 'R' AND type = 'A' AND ext = 'N' ORDER BY glcode LIMIT 1")
                        .mapTo(String.class).findOne()
                        .orElseGet(() -> jdbi.onDemand(FinGlDao.class).findFirstActiveCreditorGlName().orElse("Sundry Debtors")));
            } else {
                arApLedger = jdbi.onDemand(FinGlDao.class).findFirstActiveCreditorGlName().orElse("Sundry Creditors for Expenses");
            }
            refsBuilder.arApLedgerName(arApLedger.trim());
            logs.add("Selected AR/AP Ledger: " + arApLedger.trim());

            // 3. City (admcity)
            String city = jdbi.onDemand(AdmCityDao.class)
                    .findFirstActiveCity()
                    .orElseThrow(() -> new IllegalStateException("No active City found in admcity"));
            refsBuilder.city(city.trim());
            logs.add("Selected City: " + city.trim());

            // 4. Transporter (finsl + admcls.clstype = 'T')
            String transporter = jdbi.withHandle(h -> h.createQuery(
                    "SELECT s.slname FROM finsl s JOIN admcls c ON c.clscode = s.clscode "
                            + "WHERE c.clstype = 'T' AND s.ext = 'N' ORDER BY s.slcode LIMIT 1")
                    .mapTo(String.class).findOne().orElse(null));
            if (transporter != null) {
                refsBuilder.transporterName(transporter.trim());
                logs.add("Selected Transporter: " + transporter.trim());
            }

            // 5. Tax Region & Trade Group (Vendor / Customer / Channel)
            if (domain == SubLedgerDomain.VENDOR || domain == SubLedgerDomain.CUSTOMER || domain == SubLedgerDomain.CHANNEL) {
                String taxRegion = jdbi.onDemand(AdmCmpTaxDao.class).findFirstActiveTaxRegion().orElse(null);
                if (taxRegion != null) {
                    refsBuilder.taxRegion(taxRegion.trim());
                    logs.add("Selected Tax Region: " + taxRegion.trim());
                }
                String tradeGroup = jdbi.onDemand(FinTradeGrpDao.class).findFirstActiveTradeGroup().orElse(null);
                if (tradeGroup != null) {
                    refsBuilder.tradeGroup(tradeGroup.trim());
                    logs.add("Selected Trade Group: " + tradeGroup.trim());
                }
            }

            // 6. Customer Sales references (Sales Term, Price List, Credit Rating, Agent, Sales GL)
            if (domain == SubLedgerDomain.CUSTOMER) {
                String salesTerm = tryOptionalQuery(jdbi,
                        "SELECT saltermname FROM saltermmain WHERE ext = 'N' ORDER BY saltermcode LIMIT 1");
                if (salesTerm != null) {
                    refsBuilder.salesTerm(salesTerm);
                    logs.add("Selected Sales Term: " + salesTerm);
                }
                String priceList = tryOptionalQuery(jdbi,
                        "SELECT pricelistname FROM salpricelistmain ORDER BY pricelistcode LIMIT 1");
                if (priceList == null) {
                    priceList = tryOptionalQuery(jdbi,
                            "SELECT name FROM salpricelistmain ORDER BY 1 LIMIT 1");
                }
                if (priceList != null) {
                    refsBuilder.priceListName(priceList);
                    logs.add("Selected Price List: " + priceList);
                }
                String creditRating = tryOptionalQuery(jdbi,
                        "SELECT name FROM salcreditrating WHERE ext = 'N' ORDER BY code LIMIT 1");
                if (creditRating != null) {
                    refsBuilder.creditRating(creditRating);
                    logs.add("Selected Credit Rating: " + creditRating);
                }
                String agentName = tryOptionalQuery(jdbi,
                        "SELECT s.slname FROM finsl s JOIN admcls c ON c.clscode = s.clscode "
                                + "WHERE c.clstype = 'A' AND s.ext = 'N' ORDER BY s.slcode LIMIT 1");
                if (agentName != null) {
                    refsBuilder.agentName(agentName);
                    logs.add("Selected Agent: " + agentName);
                }
                String salesGl = tryOptionalQuery(jdbi,
                        "SELECT glname FROM fingl WHERE ext = 'N' AND type = 'I' AND srctype = 'G' AND costapp = 'N' ORDER BY glcode LIMIT 1");
                if (salesGl != null) {
                    refsBuilder.salesLedgerName(salesGl);
                    logs.add("Selected Sales Ledger: " + salesGl);
                }
            }

            // 7. Vendor Procurement references
            if (domain == SubLedgerDomain.VENDOR) {
                String purchaseTerm = jdbi.onDemand(PurTermMainDao.class).findFirstActivePurchaseTerm().orElse(null);
                if (purchaseTerm != null) {
                    refsBuilder.purchaseTerm(purchaseTerm.trim());
                    logs.add("Selected Purchase Term: " + purchaseTerm.trim());
                }
                String purchaseLedger = jdbi.onDemand(FinGlDao.class).findFirstActivePurchaseGlName().orElse(null);
                if (purchaseLedger != null) {
                    refsBuilder.purchaseGlName(purchaseLedger.trim());
                    logs.add("Selected Purchase Ledger: " + purchaseLedger.trim());
                }
            }

            // 8. General Ledger (for Finance -> General Ledger transact grid)
            String generalGl = jdbi.withHandle(h -> h.createQuery(
                    "SELECT glname FROM fingl WHERE ext = 'N' AND srctype = 'G' AND costapp = 'N' ORDER BY glcode LIMIT 1")
                    .mapTo(String.class).findOne().orElse(arApLedger));
            refsBuilder.purchaseGlName(generalGl.trim());

            // 9. Existing SLID for duplicate negative scenario
            String existingSlid = jdbi.onDemand(FinSlDao.class).findFirstActiveSlid().orElse(null);
            if (existingSlid != null) {
                refsBuilder.existingSlid(existingSlid.trim());
                logs.add("Selected Existing ID (for duplicate): " + existingSlid.trim());
            }
        } catch (IllegalStateException e) {
            Log.error("[SubLedgerDbRefResolver] Missing master ref for {}: {}", domain, e.getMessage());
            throw e;
        } catch (Exception e) {
            Log.error("[SubLedgerDbRefResolver] DB error resolving refs for {}: {}", domain, e.getMessage(), e);
            throw new IllegalStateException("Failed to query live DB refs for " + domain.getDisplayName() + ": " + e.getMessage(), e);
        } finally {
            List<String> capturedSql = DbQueryBuffer.flush();
            if (capturedSql != null && !capturedSql.isEmpty()) {
                logs.addAll(capturedSql);
            }
        }

        SubLedgerLiveDbRefs refs = refsBuilder.build();
        refs.setDbGatheringLog(logs);
        return refs;
    }

    private static String tryOptionalQuery(Jdbi jdbi, String sql) {
        try {
            return jdbi.withHandle(h -> h.createQuery(sql)
                    .mapTo(String.class)
                    .findOne()
                    .map(String::trim)
                    .orElse(null));
        } catch (Exception e) {
            Log.debug("[SubLedgerDbRefResolver] Optional lookup skipped ({}): {}", sql, e.getMessage());
            return null;
        }
    }
}
