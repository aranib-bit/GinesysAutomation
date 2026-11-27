package com.gsl.validation.db.master;

import com.gsl.database.DatabaseManager;
import com.gsl.database.dao.finance.FinGlDao;
import com.gsl.database.dao.finance.FinGlSiteDao;
import com.gsl.model.finance.FinGl;
import com.gsl.model.finance.FinGlSite;
import com.gsl.pages.enums.master.LedgerNatureOption;
import com.gsl.reports.DatabaseLogger;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.validation.ValidationSwitches;
import org.jdbi.v3.core.Jdbi;
import org.testng.asserts.SoftAssert;

import java.util.List;

/**
 * Leveled soft-assert DB validator for Finance Ledger ({@code fingl} + {@code fingl_site}).
 * Mirrors {@link SubLedgerDbValidator} with per-level summary boxes.
 */
public final class LedgerDbValidator {

    private LedgerDbValidator() {}

    public static void validate(MergedFinanceLedgerData data, SoftAssert softAssert) {
        if (!ValidationSwitches.run(ValidationSwitches.Area.DB)) {
            DatabaseLogger.validationStart("Ledger DB Validation (Skipped)");
            return;
        }
        Jdbi jdbi = DatabaseManager.getJdbi();
        FinGlDao glDao = jdbi.onDemand(FinGlDao.class);

        FinGl gl = glDao.findByGlName(data.getLedgerName());
        softAssert.assertNotNull(gl, "[L1] Ledger row not found in fingl for glname=" + data.getLedgerName());
        if (gl == null) {
            DatabaseLogger.checkFailed("L1 Header", "fingl row missing for glname=" + data.getLedgerName());
            return;
        }

        // L1: Header & Core Flags
        String natureExpected = data.getNature() != null ? data.getNature().dbCode() : LedgerNatureOption.GENERAL.dbCode();
        String slappExpected = data.isSubLedgerApplicable() ? "Y" : "N";
        String costappExpected = data.isSiteApplicable() ? "Y" : "N";

        softAssert.assertEquals(gl.getSrctype(), natureExpected, "[L1] fingl.srctype mismatch");
        softAssert.assertEquals(gl.getSlapp(), slappExpected, "[L1] fingl.slapp mismatch");
        softAssert.assertEquals(gl.getCostapp(), costappExpected, "[L1] fingl.costapp mismatch");

        LedgerNatureOption natureOpt = LedgerNatureOption.fromDbCode(gl.getSrctype());
        String natureLabel = natureOpt != null ? natureOpt.label() : gl.getSrctype();
        DatabaseLogger.checkPassed("L1 Header", "fingl glcode=" + gl.getGlcode() + " (" + gl.getGlname() + ")"
                + ", srctype=" + gl.getSrctype() + " (" + natureLabel + ")"
                + ", slapp=" + gl.getSlapp()
                + ", costapp=" + gl.getCostapp());

        // L2: Extended fields in fingl (abbre, pan, chqlabel)
        var rowMap = jdbi.withHandle(h -> h.createQuery(
                "SELECT abbre, pan, chqlabel FROM fingl WHERE glcode = :glcode")
                .bind("glcode", gl.getGlcode())
                .mapToMap()
                .findOne()
                .orElse(java.util.Map.of()));
        if (data.getAbbreviation() != null) {
            Object actualAbbre = rowMap.get("abbre");
            softAssert.assertEquals(actualAbbre != null ? actualAbbre.toString().trim() : null,
                    data.getAbbreviation(), "[L2] fingl.abbre mismatch");
        }
        if (data.getPanNo() != null && !data.getPanNo().isBlank()) {
            Object actualPan = rowMap.get("pan");
            softAssert.assertEquals(actualPan != null ? actualPan.toString().trim() : null,
                    data.getPanNo(), "[L2] fingl.pan mismatch");
        }
        DatabaseLogger.checkPassed("L2 Details", "fingl abbre=" + rowMap.get("abbre")
                + ", pan=" + rowMap.get("pan")
                + ", chqlabel=" + rowMap.get("chqlabel"));

        // L3: Applicable Sites (fingl_site)
        if (data.isSiteApplicable() && data.getApplicableSites() != null && !data.getApplicableSites().isEmpty()) {
            List<FinGlSite> sites = jdbi.onDemand(FinGlSiteDao.class).findByGlcode(gl.getGlcode());
            softAssert.assertFalse(sites.isEmpty(),
                    "[L3] Expected fingl_site rows for Site Applicable Ledger glcode=" + gl.getGlcode());
            DatabaseLogger.checkPassed("L3 Sites", "fingl_site rows=" + sites.size() + " for glcode=" + gl.getGlcode());
        } else {
            DatabaseLogger.checkPassed("L3 Sites", "Site Applicable=No (no fingl_site rows expected)");
        }
    }
}
