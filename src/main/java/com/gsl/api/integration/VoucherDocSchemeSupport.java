package com.gsl.api.integration;

import com.gsl.database.DatabaseManager;
import com.gsl.database.DbAvailability;
import com.gsl.database.dao.HrEmpOuDao;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.dataprovider.source.finance.common.DocSchemeMode;
import com.gsl.utils.dataprovider.source.finance.common.DocSchemeResolver;
import com.gsl.utils.dataprovider.source.finance.common.DocSchemeSelection;
import org.jdbi.v3.core.Jdbi;

import java.util.List;

/**
 * DB side of choosing a doc scheme for an API-created voucher. The API's scheme list carries no
 * counter information, so the scheme is chosen here from the DB ({@link DocSchemeResolver}, AUTO
 * mode: never an exhausted, manual or dedicated-test scheme) and its NAME is handed to the API
 * client, which picks the matching entry from {@code GET docnumberschemes}.
 */
public final class VoucherDocSchemeSupport {

    private VoucherDocSchemeSupport() {}

    /** Most capacity slots one scheme is divided into: a scheme with plenty of numbers left never limits the concurrent tests. */
    private static final int MAX_SLOTS = 200;

    /**
     * Each concurrent test takes one numbered slot of the scheme's remaining capacity ({@code SCHEME/<doccode>#<k>}, k below the numbers left), so
     * a nearly full scheme is never handed to more tests than it has numbers left - the others skip with a clear reason instead of failing at save
     * with the server's "control reached end of function without RETURN". A thread that already holds a slot of this scheme (the data source and the
     * mapper both resolve the scheme) keeps it. Released with the thread's other claims ({@code DataClaims.releaseCurrentThread}).
     *
     * @throws IllegalStateException when every slot is taken by concurrent tests or runs (callers turn it into a data-lack skip)
     */
    public static void claimCapacity(String docName, long docCode, long remaining) {
        String prefix = com.gsl.database.reservation.DataClaims.Namespace.SCHEME.name() + "/" + docCode + "#";
        if (com.gsl.database.reservation.DataClaims.heldByCurrentThread().stream().anyMatch(h -> h.startsWith(prefix))) return;
        int slots = (int) Math.max(1, Math.min(remaining, MAX_SLOTS));
        for (int k = 0; k < slots; k++) {
            if (com.gsl.database.reservation.DataClaims.tryReserve(com.gsl.database.reservation.DataClaims.Namespace.SCHEME, docCode + "#" + k)) return;
        }
        throw new IllegalStateException("doc scheme '" + docName + "' has " + remaining + " number(s) left and all of them are claimed by tests running now");
    }

    /**
     * @param menuShortcode e.g. {@code VoucherDomain.AR.getMenuShortcode()}
     * @param ownerSiteCode the voucher's owner site ({@code admsite.code}) — also decides the OU/year
     * @param empCode       the creating employee — its {@code hrdemp_ou} sites bound the choice
     * @return the chosen {@code admdocscheme.docname}
     * @throws IllegalStateException if no scheme can still generate a number
     */
    public static String resolveSchemeName(String menuShortcode, long ownerSiteCode, long empCode) {
        return resolve(menuShortcode, ownerSiteCode, empCode, false);
    }

    /**
     * As {@link #resolveSchemeName}, and additionally claims one slot of the chosen scheme's remaining capacity for the calling thread (see
     * {@link #claimCapacity}); for the voucher tests, which give the claim back in their {@code finally}. Backfill and lifecycle creators, which run on
     * data-provider threads no teardown visits, use the claim-free variant.
     */
    public static String resolveSchemeNameClaimed(String menuShortcode, long ownerSiteCode, long empCode) {
        return resolve(menuShortcode, ownerSiteCode, empCode, true);
    }

    private static String resolve(String menuShortcode, long ownerSiteCode, long empCode, boolean claim) {
        if (!DbAvailability.isAvailable()) {
            // db.available=no: no counter data to read, so return null and let the API client apply its legacy pick
            // (the preferred auto-numbered scheme, else the first one the scheme list offers).
            ReportLogger.dataBackfill("[DocScheme] {} → db.available=no, API client picks the scheme from its own list", menuShortcode);
            return null;
        }
        Jdbi jdbi = DatabaseManager.getJdbi();
        List<Long> siteCodes = jdbi.onDemand(HrEmpOuDao.class).findSiteCodesByEcode(empCode);
        DocSchemeSelection selection = DocSchemeResolver.resolve(
                jdbi, menuShortcode, siteCodes, ownerSiteCode, DocSchemeMode.AUTO);
        ReportLogger.dataBackfill("[DocScheme] {} → '{}' (doccode={}, remaining={})", menuShortcode,
                selection.docName(), selection.docCode(), selection.getChosen().getRemaining());
        if (claim) claimCapacity(selection.docName(), selection.docCode(), selection.getChosen().getRemaining());
        return selection.docName();
    }
}
