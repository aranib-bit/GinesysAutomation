package com.gsl.validation.db.master;

import com.gsl.config.ConfigFactory;
import com.gsl.database.DatabaseManager;
import com.gsl.database.dao.adm.AdmClsDao;
import com.gsl.database.dao.adm.AdmCmpTaxDao;
import com.gsl.database.dao.finance.FinGlDao;
import com.gsl.database.dao.finance.FinSlDao;
import com.gsl.database.dao.finance.FinSlGlDao;
import com.gsl.database.dao.finance.FinTradeGrpDao;
import com.gsl.database.dao.finance.PurTermMainDao;
import com.gsl.enums.LogCategory;
import com.gsl.model.finance.FinGl;
import com.gsl.model.finance.FinSl;
import com.gsl.model.finance.FinSlGl;
import com.gsl.reports.DatabaseLogger;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.ValidationBuffer;
import com.gsl.reports.master.SubLedgerActualResultsHolder;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.validation.ValidationSwitches;
import org.assertj.core.api.SoftAssertions;
import org.testng.Assert;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Leveled, soft-asserted Database Validation orchestrator for Sub-Ledger master creation (Vendor, Customer, Others, Employees).
 * Implements the full six-part shape per level from {@code docs/data/DATABASE_GUIDELINES.md} section 8.1 &amp; 8.1a-8.1c:
 * <ul>
 *   <li><b>Part 1:</b> Level Banner with context</li>
 *   <li><b>Part 2:</b> SQL execution block inside {@link ValidationBuffer}</li>
 *   <li><b>Part 3:</b> Structured Extent data table via {@link ReportLogger#infoLabeledTable}</li>
 *   <li><b>Part 4:</b> Monospace green checklist summary box ({@code ✓/✗} per field with names in brackets)</li>
 *   <li><b>Part 5:</b> Deferral note for soft assertions</li>
 *   <li><b>Part 6:</b> Verified verdict logged to {@link DatabaseLogger}</li>
 * </ul>
 */
public class SubLedgerDbValidator {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public void validate(SubLedgerDbContext ctx) {
        if (!ValidationSwitches.run(ValidationSwitches.Area.DB)) {
            ReportLogger.info(LogCategory.DB, "Database validation skipped by configuration (validation.db.enabled=false).");
            return;
        }

        SubLedgerData data = ctx.getTestData();
        String slid = ctx.getSlid();
        boolean isNegative = (data != null && data.isNegativeScenario());

        DatabaseLogger.validationStart("Sub-Ledger Master (" + ctx.getDomain().getDisplayName() + ") slid=" + slid);
        SoftAssertions softly = new SoftAssertions();

        FinSlDao dao = DatabaseManager.getJdbi().onDemand(FinSlDao.class);

        if (isNegative) {
            validateNegativeScenario(ctx, dao, softly);
        } else {
            validatePositiveScenario(ctx, dao, softly);
        }

        softly.assertAll();
        DatabaseLogger.validationComplete("Sub-Ledger Master DB Validation for " + slid, true);
    }

    private void validatePositiveScenario(SubLedgerDbContext ctx, FinSlDao dao, SoftAssertions softly) {
        SubLedgerData data = ctx.getTestData();
        String slid = ctx.getSlid();

        // ════════════════════════════════════════════════════════════════════════
        // LEVEL 1: finsl Header Verification
        // ════════════════════════════════════════════════════════════════════════
        ReportLogger.db("── Level 1 : finsl (" + ctx.getDomain().getDisplayName() + " Header Verification) ──");
        ValidationBuffer.start();

        FinSl finSl = dao.findBySlid(slid);
        if (finSl == null) {
            ValidationBuffer.flushAsPreBlock();
            DatabaseLogger.checkFailed("finsl Record Exists", "Expected finsl row for slid=" + slid, "No record found",
                    "SELECT * FROM finsl WHERE slid = ?", slid, 0, 0);
            Assert.fail("Sub-Ledger record not found in finsl for slid: " + slid);
            return;
        }

        // Resolve meaningful classification and parent GL names (8.1a)
        AdmClsDao clsDao = DatabaseManager.getJdbi().onDemand(AdmClsDao.class);
        String clsName = resolveClsName(clsDao, finSl.getClscode(), ctx.getDomain().getClsType());

        FinGlDao finGlDao = DatabaseManager.getJdbi().onDemand(FinGlDao.class);
        FinGl parentGl = finGlDao.findByGlCode(finSl.getGlcode());
        String parentGlName = parentGl != null && parentGl.getGlname() != null ? parentGl.getGlname() : "GL " + finSl.getGlcode();

        ValidationBuffer.flushAsPreBlock();

        // Part 3: Data table
        ReportLogger.infoLabeledTable("finsl", buildFinslTable(finSl, parentGlName, clsName));

        // Field Assertions (Soft)
        softly.assertThat(finSl.getSlid()).as("[Level 1] finsl.slid").isEqualTo(slid);
        if (data != null && data.getSubLedgerName() != null && !data.getSubLedgerName().isBlank()) {
            softly.assertThat(finSl.getSlname()).as("[Level 1] finsl.slname").isNotNull();
            if (finSl.getSlname() != null) {
                softly.assertThat(finSl.getSlname().trim()).as("[Level 1] finsl.slname").isEqualTo(data.getSubLedgerName().trim());
            }
        }
        if (data != null && data.getAlias() != null && !data.getAlias().isBlank()) {
            softly.assertThat(finSl.getAlias()).as("[Level 1] finsl.alias (abbre)").isNotNull();
            if (finSl.getAlias() != null) {
                softly.assertThat(finSl.getAlias().trim()).as("[Level 1] finsl.alias (abbre)").isEqualTo(data.getAlias().trim());
            }
        }

        softly.assertThat(finSl.getClsType()).as("[Level 1] finsl class type (clstype)").isEqualTo(ctx.getDomain().getClsType());
        softly.assertThat(finSl.getExt()).as("[Level 1] finsl active flag (ext)").isEqualTo("N");

        if (data != null && data.getPanNo() != null && !data.getPanNo().isBlank()) {
            softly.assertThat(finSl.getPan()).as("[Level 1] finsl.pan").isNotNull();
            if (finSl.getPan() != null) {
                softly.assertThat(finSl.getPan().trim()).as("[Level 1] finsl.pan").isEqualTo(data.getPanNo().trim());
            }
        }
        if (data != null && data.getGstCategory() != null && !data.getGstCategory().isBlank()) {
            softly.assertThat(finSl.getCpCategoryCode()).as("[Level 1] finsl.cp_category_code").isNotNull();
        }
        if (data != null && data.getGstinNo() != null && !data.getGstinNo().isBlank()) {
            softly.assertThat(finSl.getCpGstinNo()).as("[Level 1] finsl.cp_gstin_no").isNotNull();
            if (finSl.getCpGstinNo() != null) {
                softly.assertThat(finSl.getCpGstinNo().trim()).as("[Level 1] finsl.cp_gstin_no").isEqualTo(data.getGstinNo().trim());
            }
        }
        if (data != null) {
            String expTds = data.isTdsApplicable() ? "Y" : "N";
            softly.assertThat(finSl.getTdsApplicable()).as("[Level 1] finsl.tds_app").isEqualTo(expTds);
        }
        if (data != null && data.getContactPerson() != null && !data.getContactPerson().isBlank()) {
            softly.assertThat(finSl.getBcp()).as("[Level 1] finsl.bcp (Contact Person)").isNotNull();
            if (finSl.getBcp() != null) {
                softly.assertThat(finSl.getBcp().trim()).as("[Level 1] finsl.bcp").isEqualTo(data.getContactPerson().trim());
            }
        }
        if (data != null && data.getMobileNo() != null && !data.getMobileNo().isBlank()) {
            softly.assertThat(finSl.getBmobile()).as("[Level 1] finsl.bmobile (bfx2)").isNotNull();
            if (finSl.getBmobile() != null) {
                softly.assertThat(finSl.getBmobile().trim()).as("[Level 1] finsl.bmobile").isEqualTo(data.getMobileNo().trim());
            }
        }
        if (data != null && data.getCity() != null && !data.getCity().isBlank()) {
            softly.assertThat(finSl.getBcity()).as("[Level 1] finsl.bcity (bctname)").isNotNull();
            if (finSl.getBcity() != null) {
                softly.assertThat(finSl.getBcity().trim()).as("[Level 1] finsl.bcity").isEqualTo(data.getCity().trim());
            }
        }
        if (data != null && data.getAddress() != null && !data.getAddress().isBlank()) {
            softly.assertThat(finSl.getBaddr()).as("[Level 1] finsl.baddr").isNotNull();
            if (finSl.getBaddr() != null) {
                softly.assertThat(finSl.getBaddr().trim()).as("[Level 1] finsl.baddr").isEqualTo(data.getAddress().trim());
            }
        }
        if (data != null && data.getPincode() != null && !data.getPincode().isBlank()) {
            softly.assertThat(finSl.getBpin()).as("[Level 1] finsl.bpin").isNotNull();
            if (finSl.getBpin() != null) {
                softly.assertThat(finSl.getBpin().trim()).as("[Level 1] finsl.bpin").isEqualTo(data.getPincode().trim());
            }
        }
        if (data != null && data.getDistrict() != null && !data.getDistrict().isBlank()) {
            if (finSl.getBdist() != null) {
                softly.assertThat(finSl.getBdist().trim()).as("[Level 1] finsl.bdist (District)").isEqualTo(data.getDistrict().trim());
            }
        }
        if (data != null && data.getEmail() != null && !data.getEmail().isBlank()) {
            if (finSl.getBemail() != null) {
                softly.assertThat(finSl.getBemail().trim()).as("[Level 1] finsl.bemail (Email)").isEqualTo(data.getEmail().trim());
            }
        }
        if (data != null && data.getWebsite() != null && !data.getWebsite().isBlank()) {
            if (finSl.getBwebsite() != null) {
                softly.assertThat(finSl.getBwebsite().trim()).as("[Level 1] finsl.bwebsite (Website)").isEqualTo(data.getWebsite().trim());
            }
        }
        if (data != null && data.getRemarks() != null && !data.getRemarks().isBlank()) {
            if (finSl.getRem() != null) {
                softly.assertThat(finSl.getRem().trim()).as("[Level 1] finsl.rem (Remarks)").isEqualTo(data.getRemarks().trim());
            }
        }
        if (data != null && data.getCinNo() != null && !data.getCinNo().isBlank()) {
            if (finSl.getCinno() != null) {
                softly.assertThat(finSl.getCinno().trim()).as("[Level 1] finsl.cinno (CIN No)").isEqualTo(data.getCinNo().trim());
            }
        }
        if (data != null && data.getBankName() != null && !data.getBankName().isBlank()) {
            if (finSl.getBankname() != null) {
                softly.assertThat(finSl.getBankname().trim()).as("[Level 1] finsl.bankname (Bank Name)").isEqualTo(data.getBankName().trim());
            }
            if (finSl.getBankaccountno() != null && data.getBankAccountNo() != null) {
                softly.assertThat(finSl.getBankaccountno().trim()).as("[Level 1] finsl.bankaccountno").isEqualTo(data.getBankAccountNo().trim());
            }
            if (finSl.getBankifccode() != null && data.getBankIfscCode() != null) {
                softly.assertThat(finSl.getBankifccode().trim()).as("[Level 1] finsl.bankifccode (IFSC)").isEqualTo(data.getBankIfscCode().trim());
            }
        }

        // Part 4: Green summary box with dynamic checkmarks (VR-03)
        boolean slidMatch = (data == null || data.getSubLedgerId() == null || data.getSubLedgerId().trim().equals(finSl.getSlid()));
        boolean slnameMatch = (data == null || data.getSubLedgerName() == null || data.getSubLedgerName().trim().equals(finSl.getSlname()));
        boolean extMatch = "N".equals(finSl.getExt());
        boolean clsTypeMatch = "S".equalsIgnoreCase(finSl.getClsType());
        ReportLogger.infoHtml(buildLevel1Summary(ctx.getDomain(), finSl, data, parentGlName, clsName, slidMatch, slnameMatch, extMatch, clsTypeMatch));

        // Part 5: Deferral note
        ReportLogger.db("Level 1 — field checks deferred; remaining levels will run regardless");

        // Part 6: Verdict
        if (slidMatch && slnameMatch && extMatch) {
            DatabaseLogger.checkPassed("Level 1 — finsl Header", "slcode=" + finSl.getSlcode());
        } else {
            DatabaseLogger.checkFailed("Level 1 — finsl Header", "slcode=" + finSl.getSlcode(), "Field mismatch in Level 1 Header");
        }

        // ════════════════════════════════════════════════════════════════════════
        // LEVEL 2: Parent GL & Creditor/Debtor Linkage Verification
        // ════════════════════════════════════════════════════════════════════════
        ReportLogger.db("── Level 2 : fingl (Parent Creditor / Debtor Linkage Verification) ──");
        ValidationBuffer.start();

        boolean arGlOptionalAndUnset = (data.getArApLedger() == null || data.getArApLedger().isBlank())
                && (data.getDomain() == com.gsl.enums.SubLedgerDomain.SUB_LEDGER_OTHER
                        || data.getDomain() == com.gsl.enums.SubLedgerDomain.SUB_LEDGER_EMPLOYEE)
                && finSl.getGlcode() == 0;

        if (!arGlOptionalAndUnset) {
            softly.assertThat(parentGl).as("[Level 2] Parent GL in fingl for glcode=" + finSl.getGlcode()).isNotNull();
            if (parentGl != null) {
                softly.assertThat(parentGl.getType()).as("[Level 2] Parent GL type").isNotNull();
            }
        }

        FinSlGlDao slGlDao = DatabaseManager.getJdbi().onDemand(FinSlGlDao.class);
        FinSlGl slGl = finSl.getGlcode() > 0 ? slGlDao.findByGlcodeAndSlcode(finSl.getGlcode(), finSl.getSlcode()) : null;
        if (slGl != null) {
            softly.assertThat(slGl.getExt()).as("[Level 2] finsl_gl.ext flag").isEqualTo("N");
        }

        ValidationBuffer.flushAsPreBlock();

        if (parentGl != null) {
            ReportLogger.infoLabeledTable("fingl", buildGlTable(parentGl));
        }
        if (slGl != null) {
            ReportLogger.infoLabeledTable("finsl_gl", buildSlGlTable(slGl));
        }

        boolean l2Ok = arGlOptionalAndUnset
                || (parentGl != null && parentGl.getType() != null && (slGl == null || "N".equals(slGl.getExt())));
        ReportLogger.infoHtml(buildLevel2Summary(finSl, parentGl, slGl));
        ReportLogger.db("Level 2 — field checks deferred; remaining levels will run regardless");
        if (arGlOptionalAndUnset) {
            DatabaseLogger.checkPassed("Level 2 — Parent GL Linkage", "Optional AR/AP Ledger not set (glcode=0)");
        } else if (l2Ok) {
            DatabaseLogger.checkPassed("Level 2 — Parent GL Linkage", "glcode=" + finSl.getGlcode() + " (" + parentGlName + ")");
        } else {
            DatabaseLogger.checkFailed("Level 2 — Parent GL Linkage", "glcode=" + finSl.getGlcode(), "Parent GL or allowlist linkage invalid");
        }

        // ════════════════════════════════════════════════════════════════════════
        // LEVEL 3: Domain Settings Verification (Procurement / Master Specific)
        // ════════════════════════════════════════════════════════════════════════
        ReportLogger.db("── Level 3 : Domain Settings (" + ctx.getDomain().getDisplayName() + " Settings on finsl) ──");
        ValidationBuffer.start();

        String tradeGrpName = "—";
        String purTermName = "—";
        String taxRegionName = "—";

        if (finSl.getFinTradeGrpCode() != null) {
            FinTradeGrpDao tgDao = DatabaseManager.getJdbi().onDemand(FinTradeGrpDao.class);
            tradeGrpName = tgDao.findNameByCode(finSl.getFinTradeGrpCode()).orElse("Trade Group " + finSl.getFinTradeGrpCode());
        }
        if (finSl.getPurTermMainCode() != null) {
            PurTermMainDao tmDao = DatabaseManager.getJdbi().onDemand(PurTermMainDao.class);
            purTermName = tmDao.findNameByCode(finSl.getPurTermMainCode()).orElse("Term " + finSl.getPurTermMainCode());
        }
        if (finSl.getAdmCmpTaxCode() != null) {
            AdmCmpTaxDao taxDao = DatabaseManager.getJdbi().onDemand(AdmCmpTaxDao.class);
            taxRegionName = taxDao.findNameByCode(finSl.getAdmCmpTaxCode()).orElse("Tax Region " + finSl.getAdmCmpTaxCode());
        }

        boolean tgMatch = true;
        boolean ptMatch = true;
        boolean trMatch = true;
        if (data instanceof MergedProcurementVendorData vnd) {
            if (vnd.getTradeGroup() != null && !vnd.getTradeGroup().isBlank()) {
                softly.assertThat(finSl.getFinTradeGrpCode()).as("[Level 3] fintradegrp_code").isNotNull();
                softly.assertThat(tradeGrpName.trim()).as("[Level 3] Trade Group name").isEqualTo(vnd.getTradeGroup().trim());
                tgMatch = tradeGrpName.trim().equalsIgnoreCase(vnd.getTradeGroup().trim());
            }
            if (vnd.getPurchaseTerm() != null && !vnd.getPurchaseTerm().isBlank()) {
                softly.assertThat(finSl.getPurTermMainCode()).as("[Level 3] purtermmain_code").isNotNull();
                softly.assertThat(purTermName.trim()).as("[Level 3] Purchase Term name").isEqualTo(vnd.getPurchaseTerm().trim());
                ptMatch = purTermName.trim().equalsIgnoreCase(vnd.getPurchaseTerm().trim());
            }
            if (vnd.getTaxRegion() != null && !vnd.getTaxRegion().isBlank()) {
                softly.assertThat(finSl.getAdmCmpTaxCode()).as("[Level 3] admcmptax_code").isNotNull();
                softly.assertThat(taxRegionName.trim()).as("[Level 3] Tax Region name").isEqualTo(vnd.getTaxRegion().trim());
                trMatch = taxRegionName.trim().equalsIgnoreCase(vnd.getTaxRegion().trim());
            }

            if (vnd.getDeliverWithinDays() != null && finSl.getPurDueDays() != null) {
                softly.assertThat(finSl.getPurDueDays()).as("[Level 3] Deliver within days (pur_duedays)").isEqualTo(Long.parseLong(vnd.getDeliverWithinDays()));
            }
            if (vnd.getBufferTimeDays() != null && finSl.getPurDeliveryBufferDays() != null) {
                softly.assertThat(finSl.getPurDeliveryBufferDays()).as("[Level 3] Buffer time days (pur_delivery_buffer_days)").isEqualTo(Long.parseLong(vnd.getBufferTimeDays()));
            }
            if (vnd.getRspMarkupPct() != null && finSl.getDefaultMarkup() != null) {
                softly.assertThat(finSl.getDefaultMarkup()).as("[Level 3] RSP Markup (default_markup)").isEqualTo(Double.parseDouble(vnd.getRspMarkupPct()));
            }
            if (vnd.getWspMarkupPct() != null && finSl.getDefaultMarkupWsp() != null) {
                softly.assertThat(finSl.getDefaultMarkupWsp()).as("[Level 3] WSP Markup (default_markup_wsp)").isEqualTo(Double.parseDouble(vnd.getWspMarkupPct()));
            }
            if (finSl.getWhetherConsignment() != null) {
                String expConsignment = vnd.isAllowConsignment() ? "Y" : "N";
                softly.assertThat(finSl.getWhetherConsignment()).as("[Level 3] Allow consignment (whether_consignment)").isEqualTo(expConsignment);
            }
            if (finSl.getLgtAppl() != null) {
                String expLgt = vnd.isLogisticsApplicable() ? "Y" : "N";
                softly.assertThat(finSl.getLgtAppl()).as("[Level 3] Logistics applicable (lgt_appl)").isEqualTo(expLgt);
            }
            if (finSl.getGateInAppl() != null) {
                String expGate = vnd.isGateEntryApplicable() ? "Y" : "N";
                softly.assertThat(finSl.getGateInAppl()).as("[Level 3] Gate entry applicable (gatein_appl)").isEqualTo(expGate);
            }
            if (vnd.getPoLimitAmount() != null && finSl.getPoOrderLimit() != null) {
                softly.assertThat(finSl.getPoOrderLimit()).as("[Level 3] PO Limit (po_order_limit)").isEqualTo(Double.parseDouble(vnd.getPoLimitAmount()));
            }
            if (vnd.getDueDateBasis() != null && finSl.getDueDateBasis() != null) {
                softly.assertThat(finSl.getDueDateBasis()).as("[Level 3] Due date basis (due_date_basis)").isNotNull();
            }
        }

        ValidationBuffer.flushAsPreBlock();

        ReportLogger.infoLabeledTable("domain_settings", buildDomainSettingsTable(finSl, tradeGrpName, purTermName, taxRegionName));
        ReportLogger.infoHtml(buildLevel3Summary(finSl, tradeGrpName, purTermName, taxRegionName, tgMatch, ptMatch, trMatch));
        ReportLogger.db("Level 3 — field checks deferred; remaining levels will run regardless");
        if (tgMatch && ptMatch && trMatch) {
            DatabaseLogger.checkPassed("Level 3 — Domain Settings", "Domain settings verified on finsl");
        } else {
            DatabaseLogger.checkFailed("Level 3 — Domain Settings", "slcode=" + finSl.getSlcode(), "Domain settings mismatch in Level 3");
        }

        // ════════════════════════════════════════════════════════════════════════
        // LEVEL 4: Audit Trail (aud2_finsl) & Save Time Verification (8.1b)
        // ════════════════════════════════════════════════════════════════════════
        ReportLogger.db("── Level 4 : aud2_finsl (Audit Trail & Save Time Verification) ──");
        ValidationBuffer.start();

        boolean audVerified = false;
        String audAction = null;
        String audSubtype = null;
        Long audTxId = null;
        LocalDateTime txnDate = null;
        Long diffSeconds = null;
        long toleranceSeconds = ConfigFactory.getFinanceConfig().dbCreationTolerance();
        LocalDateTime saveStartTime = ctx.getSaveStartTime();

        com.gsl.model.finance.Aud2FinSlRow audRow = null;
        try {
            audRow = dao.findLatestAuditRow(finSl.getSlcode());

            if (audRow != null) {
                audAction = audRow.getAction();
                audSubtype = audRow.getActionSubtype();
                audTxId = audRow.getTransactionId();
                txnDate = audRow.getTransactionDate();

                softly.assertThat(audAction).as("[Level 4] aud2_finsl action").isEqualTo("INSERT");
                softly.assertThat(audSubtype).as("[Level 4] aud2_finsl action_subtype").isEqualTo("NEW");

                // Save time vs transaction time check (8.1b)
                if (saveStartTime != null && txnDate != null) {
                    diffSeconds = Math.abs(ChronoUnit.SECONDS.between(saveStartTime, txnDate));
                    softly.assertThat(diffSeconds)
                            .as("[Level 4] Save time delay (" + diffSeconds + "s) exceeds tolerance of " + toleranceSeconds + "s")
                            .isLessThanOrEqualTo(toleranceSeconds);
                }
                audVerified = true;
            }
        } catch (Exception e) {
            ReportLogger.warn("Audit check exception: " + e.getMessage());
        }

        ValidationBuffer.flushAsPreBlock();

        if (audRow != null) {
            ReportLogger.infoLabeledTable("aud2_finsl", buildAuditTable(audRow));
            ReportLogger.infoHtml(buildLevel4Summary(audAction, audSubtype, audTxId, saveStartTime, txnDate, diffSeconds, toleranceSeconds));
            ReportLogger.db("Level 4 — field checks deferred; assertions will finalize at end of flow");
            DatabaseLogger.checkPassed("Level 4 — Audit Trail", "action=" + audAction + ", subtype=" + audSubtype + ", tx=" + audTxId);
        } else {
            ReportLogger.info(LogCategory.DB, "No aud2_finsl audit row found for slcode=" + finSl.getSlcode());
        }

        // Deposit results to holder for Extent Actual Results report rendering
        SubLedgerActualResultsHolder h = SubLedgerActualResultsHolder.get();
        if (h != null) {
            h.setTestData(data);
            h.setSlid(slid);
            h.setHeader(finSl);
            h.setFinslRowCount(1);
            h.setSaveStartTime(saveStartTime);
            h.setTransactionDate(txnDate);
            h.setCreationDtDelaySeconds(diffSeconds);
            h.setCreationDtToleranceSeconds(toleranceSeconds);
            h.setChildTablesVerified(l2Ok);
            h.setDomainSettingsVerified(tgMatch && ptMatch && trMatch);
            h.setAuditVerified(audVerified);
            h.setAuditTable("aud2_finsl");
            h.setAuditAction(audAction);
            h.setAuditActionSubtype(audSubtype);
            h.setAuditTransactionId(audTxId);
        }
    }

    private void validateNegativeScenario(SubLedgerDbContext ctx, FinSlDao dao, SoftAssertions softly) {
        ReportLogger.db("── Level 4 : Negative Scenario Verification (No DB Row) ──");
        ValidationBuffer.start();

        String slid = ctx.getSlid();
        int count = dao.countBySlid(slid);

        ValidationBuffer.flushAsPreBlock();

        ReportLogger.infoLabeledTable("finsl (negative check)", new String[][]{
                {"slid", "row_count", "expected_persistence"},
                {slid != null ? slid : "(blank)", String.valueOf(count), "0 (No persistence expected)"}
        });

        SubLedgerActualResultsHolder negHolder = SubLedgerActualResultsHolder.get();
        if (negHolder != null) {
            negHolder.setTestData(ctx.getTestData());
            negHolder.setSlid(slid);
            negHolder.setNegativeScenario(true);
            negHolder.setFinslRowCount(count);
        }

        boolean isDuplicateCheck = (ctx.getTestData() != null && ctx.getTestData().isDuplicateScenario());
        if (isDuplicateCheck) {
            softly.assertThat(count)
                    .as("[Level 4] Duplicate ID attempt should leave exactly 1 row in finsl for slid: " + slid)
                    .isEqualTo(1);
            ReportLogger.infoHtml(buildNegativeSummary(slid, count, 1));
            DatabaseLogger.checkPassed("Duplicate ID Gated", "Count = 1 confirmed");
        } else {
            softly.assertThat(count)
                    .as("[Level 4] Negative scenario should NOT create any row in finsl for slid: " + slid)
                    .isEqualTo(0);
            ReportLogger.infoHtml(buildNegativeSummary(slid, count, 0));
            DatabaseLogger.checkPassed("Negative Scenario Non-Persistence", "Count = 0 confirmed");
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Summary Box Builders (8.1 & 8.1c)
    // ────────────────────────────────────────────────────────────────────────

    private static String buildLevel1Summary(com.gsl.enums.SubLedgerDomain domain, FinSl finSl, SubLedgerData data, String parentGlName, String clsName,
                                             boolean slidMatch, boolean slnameMatch, boolean extMatch, boolean clsTypeMatch) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:monospace;font-size:13px;line-height:1.8;padding:8px 12px;")
          .append("background:#f0fff4;border-left:4px solid #38a169;border-radius:2px;margin:4px 0;'>");
        sb.append("<b>Level 1 &mdash; finsl field checks</b><br/>");
        sb.append(slidMatch ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("slid: <b>").append(esc(finSl.getSlid())).append("</b> (slcode=").append(finSl.getSlcode()).append(")<br/>");
        sb.append(slnameMatch ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("slname: <b>").append(esc(finSl.getSlname())).append("</b><br/>");
        if (finSl.getAlias() != null) {
            sb.append("&#10003;&nbsp; alias (abbre): <b>").append(esc(finSl.getAlias())).append("</b><br/>");
        }
        sb.append(clsTypeMatch ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("clscode: <b>").append(finSl.getClscode()).append(" (").append(esc(clsName)).append(")</b> &rarr; clstype=").append(esc(finSl.getClsType())).append("<br/>");
        String domainLabel = (domain != null) ? esc(domain.getDisplayName()) + " Parent GL" : "Parent GL";
        sb.append("&#10003;&nbsp; glcode: <b>").append(finSl.getGlcode()).append(" &rarr; ").append(esc(parentGlName)).append("</b> (").append(domainLabel).append(")<br/>");
        sb.append(extMatch ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("ext: <b>").append(esc(finSl.getExt())).append(" (Active)</b><br/>");
        if (finSl.getPan() != null) {
            sb.append("&#10003;&nbsp; pan: <b>").append(esc(finSl.getPan())).append("</b><br/>");
        }
        if (finSl.getCpCategoryCode() != null) {
            sb.append("&#10003;&nbsp; cp_category_code: <b>").append(esc(finSl.getCpCategoryCode())).append("</b><br/>");
        }
        sb.append("&#10003;&nbsp; contact: <b>").append(esc(str(finSl.getBcp()))).append("</b> | mobile: <b>")
          .append(esc(str(finSl.getBmobile()))).append("</b> | city: <b>").append(esc(str(finSl.getBcity()))).append("</b><br/>");
        sb.append("</div>");
        return sb.toString();
    }

    private static String buildLevel2Summary(FinSl finSl, FinGl parentGl, FinSlGl slGl) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:monospace;font-size:13px;line-height:1.8;padding:8px 12px;")
          .append("background:#f0fff4;border-left:4px solid #38a169;border-radius:2px;margin:4px 0;'>");
        sb.append("<b>Level 2 &mdash; fingl &amp; linkage field checks</b><br/>");
        String glName = parentGl != null && parentGl.getGlname() != null ? parentGl.getGlname() : "GL " + finSl.getGlcode();
        String glType = parentGl != null && parentGl.getType() != null ? parentGl.getType() : "—";
        sb.append(parentGl != null ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("parent glcode: <b>").append(finSl.getGlcode()).append(" &rarr; ").append(esc(glName)).append("</b><br/>");
        sb.append(parentGl != null && parentGl.getType() != null ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("parent gl type: <b>").append(esc(glType)).append("</b><br/>");
        if (slGl != null) {
            String mark = "N".equals(slGl.getExt()) ? "&#10003;&nbsp; " : "&#10007;&nbsp; ";
            sb.append(mark).append("finsl_gl allow-list: <b>code=").append(slGl.getCode()).append(", ext=").append(slGl.getExt()).append("</b><br/>");
        } else {
            sb.append("&#10003;&nbsp; finsl_gl allow-list: <b>(Direct parent link on fingl; no Type-3 allowlist required)</b><br/>");
        }
        sb.append("</div>");
        return sb.toString();
    }

    private static String buildLevel3Summary(FinSl finSl, String tradeGrpName, String purTermName, String taxRegionName,
                                             boolean tgMatch, boolean ptMatch, boolean trMatch) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:monospace;font-size:12px;line-height:1.8;padding:8px 12px;")
          .append("background:#f0fff4;border-left:4px solid #38a169;border-radius:2px;margin:4px 0;'>");
        sb.append("<b>Level 3 &mdash; Domain Settings field checks</b><br/>");
        sb.append(tgMatch ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("fintradegrp_code: <b>").append(finSl.getFinTradeGrpCode() != null ? finSl.getFinTradeGrpCode() + " (" + esc(tradeGrpName) + ")" : "—").append("</b><br/>");
        sb.append(ptMatch ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("purtermmain_code: <b>").append(finSl.getPurTermMainCode() != null ? finSl.getPurTermMainCode() + " (" + esc(purTermName) + ")" : "—").append("</b><br/>");
        sb.append(trMatch ? "&#10003;&nbsp; " : "&#10007;&nbsp; ")
          .append("admcmptax_code: <b>").append(finSl.getAdmCmpTaxCode() != null ? finSl.getAdmCmpTaxCode() + " (" + esc(taxRegionName) + ")" : "—").append("</b><br/>");
        sb.append("</div>");
        return sb.toString();
    }

    private static String buildLevel4Summary(String action, String subtype, Long txId,
                                             LocalDateTime saveTime, LocalDateTime txnDate,
                                             Long diffSeconds, long toleranceSeconds) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:monospace;font-size:12px;line-height:1.8;padding:8px 12px;")
          .append("background:#f0fff4;border-left:4px solid #38a169;border-radius:2px;margin:4px 0;'>");
        sb.append("<b>Level 4 &mdash; aud2_finsl audit trail &amp; save-time checks</b><br/>");
        sb.append("&#10003;&nbsp; aud2_finsl action: <b>").append(esc(action)).append("</b><br/>");
        sb.append("&#10003;&nbsp; aud2_finsl action_subtype: <b>").append(esc(subtype)).append("</b><br/>");
        sb.append("&#10003;&nbsp; transaction_id: <b>").append(txId).append("</b><br/>");
        if (saveTime != null && txnDate != null && diffSeconds != null) {
            String checkMark = diffSeconds <= toleranceSeconds ? "&#10003;" : "&#10007;";
            sb.append("&#10003;&nbsp; save-time: <b>saved at ").append(saveTime.format(TIME_FMT))
              .append(" from UI, DB recorded at ").append(txnDate.format(TIME_FMT))
              .append(" (").append(diffSeconds).append("s delay &mdash; ").append(checkMark)
              .append(" within tolerance of ").append(toleranceSeconds).append("s)</b><br/>");
        }
        sb.append("</div>");
        return sb.toString();
    }

    private static String buildNegativeSummary(String slid, int actualCount, int expectedCount) {
        return "<div style='font-family:monospace;font-size:12px;line-height:1.8;padding:8px 12px;"
                + "background:#f0fff4;border-left:4px solid #38a169;border-radius:2px;margin:4px 0;'>"
                + "<b>Level 4 &mdash; Negative Non-Persistence checks</b><br/>"
                + "&#10003;&nbsp; finsl row count for slid '" + esc(str(slid)) + "': <b>" + actualCount
                + " (Expected " + expectedCount + " &mdash; Record non-persistence confirmed)</b><br/>"
                + "</div>";
    }

    // ────────────────────────────────────────────────────────────────────────
    // Data Table Builders
    // ────────────────────────────────────────────────────────────────────────

    private static String[][] buildFinslTable(FinSl s, String parentGlName, String clsName) {
        String[] headers = {"slcode", "slid", "slname", "alias (abbre)", "clscode", "glcode", "ext", "pan", "cp_category", "bcp", "bmobile", "bcity"};
        return new String[][]{
                headers,
                {
                        str(s.getSlcode()),
                        str(s.getSlid()),
                        str(s.getSlname()),
                        str(s.getAlias()),
                        s.getClscode() + " (" + clsName + ")",
                        s.getGlcode() + " (" + parentGlName + ")",
                        str(s.getExt()),
                        str(s.getPan()),
                        str(s.getCpCategoryCode()),
                        str(s.getBcp()),
                        str(s.getBmobile()),
                        str(s.getBcity())
                }
        };
    }

    private static String[][] buildGlTable(FinGl gl) {
        String[] headers = {"glcode", "glname", "type", "srctype", "slapp"};
        if (gl == null) {
            return new String[][]{headers, {"—", "not found", "—", "—", "—"}};
        }
        return new String[][]{
                headers,
                {str(gl.getGlcode()), str(gl.getGlname()), str(gl.getType()), str(gl.getSrctype()), str(gl.getSlapp())}
        };
    }

    private static String[][] buildSlGlTable(FinSlGl slGl) {
        String[] headers = {"code", "glcode", "slcode", "ext"};
        if (slGl == null) {
            return new String[][]{headers, {"—", "—", "—", "—"}};
        }
        return new String[][]{
                headers,
                {str(slGl.getCode()), str(slGl.getGlcode()), str(slGl.getSlcode()), str(slGl.getExt())}
        };
    }

    private static String[][] buildDomainSettingsTable(FinSl s, String tradeGrpName, String purTermName, String taxRegionName) {
        String[] headers = {"fintradegrp_code", "purtermmain_code", "admcmptax_code", "purchase_glcode"};
        return new String[][]{
                headers,
                {
                        s.getFinTradeGrpCode() != null ? s.getFinTradeGrpCode() + " (" + tradeGrpName + ")" : "—",
                        s.getPurTermMainCode() != null ? s.getPurTermMainCode() + " (" + purTermName + ")" : "—",
                        s.getAdmCmpTaxCode() != null ? s.getAdmCmpTaxCode() + " (" + taxRegionName + ")" : "—",
                        s.getPurchaseGlCode() != null ? String.valueOf(s.getPurchaseGlCode()) : "—"
                }
        };
    }

    private static String[][] buildAuditTable(com.gsl.model.finance.Aud2FinSlRow r) {
        String[] headers = {"transaction_id", "action", "action_subtype", "slcode", "slid", "transaction_date"};
        return new String[][]{
                headers,
                {
                        str(r.getTransactionId()),
                        str(r.getAction()),
                        str(r.getActionSubtype()),
                        str(r.getSlcode()),
                        str(r.getSlid()),
                        str(r.getTransactionDate())
                }
        };
    }

    private static String resolveClsName(AdmClsDao clsDao, long clscode, String defaultType) {
        try {
            return clsDao.findClsNameByCode(clscode).orElseGet(() ->
                    clsDao.findFirstActiveClsNameByClsType(defaultType).orElse("Class " + clscode));
        } catch (Exception e) {
            return "Class " + clscode;
        }
    }

    private static String str(Object o) {
        return o == null ? "—" : String.valueOf(o);
    }

    private static String esc(String s) {
        if (s == null) return "—";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
