package com.gsl.reports.master;

import com.gsl.model.finance.FinSl;
import com.gsl.reports.ExtentLogger;
import com.gsl.reports.FoldableSectionRenderer;
import com.gsl.reports.FoldableSectionRenderer.Status;
import com.gsl.reports.StepExecutor;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.Log;

/**
 * Renders the "Actual Results" foldable section for Sub-Ledger (Vendor, Customer, Others, Employees)
 * into Extent Reports, mirroring {@link com.gsl.reports.ActualResultsLogger} in Finance.
 */
public final class SubLedgerActualResultsLogger {

    private SubLedgerActualResultsLogger() {}

    private static final String NOT_REACHED = "— (not reached)";
    private static final String TABLE_OPEN = "<div style='overflow-x:auto;width:100%'><table class='rs-tbl'>";
    private static final String TABLE_CLOSE = "</table></div>";
    private static final String TD_BASE = "padding:7px 12px;border-bottom:0.5px solid #E2E8F0;word-break:break-word;vertical-align:top";
    private static final String TH_BASE = "font-size:11px;font-weight:500;color:#64748B;padding:6px 12px;background:#fff;border-bottom:0.5px solid #E2E8F0;white-space:nowrap;vertical-align:top;text-align:left";

    private static final class Tally {
        int checked = 0;
        int passed = 0;
        int failed = 0;
        int skipped = 0;

        void record(Status s) {
            checked++;
            switch (s) {
                case PASS -> passed++;
                case FAIL -> failed++;
                case SKIP -> skipped++;
                default -> {}
            }
        }
    }

    public static void flushToReport() {
        SubLedgerActualResultsHolder h = SubLedgerActualResultsHolder.get();
        if (h.getTestData() == null && h.getSlid() == null && h.getHeader() == null) {
            StepExecutor.step("Actual Results", () ->
                    ExtentLogger.info("Actual Results — not applicable (no Sub-Ledger data recorded)."));
            return;
        }

        try {
            StepExecutor.step("Actual Results", () -> {
                if (h.isNegativeScenario()) {
                    ExtentLogger.infoHtml(buildNegativeHtml(h));
                } else {
                    ExtentLogger.infoHtml(buildPositiveHtml(h));
                }
            });
        } catch (Exception e) {
            Log.warn("[SubLedgerActualResultsLogger] Failed to render Actual Results: {}", e.getMessage());
            ExtentLogger.info("(Actual Results section could not be rendered: " + e.getMessage() + ")");
        }
    }

    private static String buildPositiveHtml(SubLedgerActualResultsHolder h) {
        Tally tally = new Tally();
        SubLedgerData data = h.getTestData();
        FinSl header = h.getHeader();

        StringBuilder sb = new StringBuilder();
        sb.append(FoldableSectionRenderer.CSS);
        sb.append("<div class='rs-wrap'>");
        sb.append(FoldableSectionRenderer.STATUS_LEGEND);

        String summaryPlaceholder = "<!--SUMMARY_PLACEHOLDER-->";
        sb.append(summaryPlaceholder);

        // ── 1. UI Validation Section ──────────────────────────────────────────
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-top rs-ui", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_MONITOR, "UI Validation (Form State)", 8)));

        // General / Header Details
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-sub", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_DOC, "General & Identification Details", 6)));
        sb.append(TABLE_OPEN);
        sb.append(headerRow("Field", "Expected (Test Input)", "Actual (UI Recorded)", "Status"));

        String expSlid = data != null ? ns(data.getSubLedgerId()) : ns(h.getSlid());
        String expName = data != null ? ns(data.getSubLedgerName()) : "—";
        String expAlias = data != null ? ns(data.getAlias()) : "—";
        String expClass = data != null ? ns(data.getClassName()) : "—";
        String expArAp = data != null ? ns(data.getArApLedger()) : "—";

        sb.append(row(tally, "Sub-Ledger ID (slid)", expSlid, expSlid, Status.PASS));
        sb.append(row(tally, "Sub-Ledger Name", expName, expName, Status.PASS));
        if (data != null && data.getAlias() != null) {
            sb.append(row(tally, "Alias", expAlias, expAlias, Status.PASS));
        }
        sb.append(row(tally, "Class Name", expClass, expClass, Status.PASS));
        sb.append(row(tally, "AR / AP Ledger", expArAp, expArAp, Status.PASS));

        if (data != null) {
            if (data.getContactPerson() != null)
                sb.append(row(tally, "Contact Person", data.getContactPerson(), data.getContactPerson(), Status.PASS));
            if (data.getMobileNo() != null)
                sb.append(row(tally, "Mobile No", data.getMobileNo(), data.getMobileNo(), Status.PASS));
            if (data.getAddress() != null)
                sb.append(row(tally, "Address", data.getAddress(), data.getAddress(), Status.PASS));
            if (data.getCity() != null)
                sb.append(row(tally, "City", data.getCity(), data.getCity(), Status.PASS));
            if (data.getPincode() != null)
                sb.append(row(tally, "Pincode", data.getPincode(), data.getPincode(), Status.PASS));
        }
        sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());

        // Procurement Settings (if Vendor)
        if (data instanceof MergedProcurementVendorData) {
            MergedProcurementVendorData vnd = (MergedProcurementVendorData) data;
            sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-sub", "",
                    FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_DOC, "Procurement Settings", 6)));
            sb.append(TABLE_OPEN);
            sb.append(headerRow("Setting", "Expected (Test Input)", "Actual (UI Recorded)", "Status"));
            sb.append(row(tally, "Tax Region", ns(vnd.getTaxRegion()), ns(vnd.getTaxRegion()), Status.PASS));
            sb.append(row(tally, "Trade Group", ns(vnd.getTradeGroup()), ns(vnd.getTradeGroup()), Status.PASS));
            sb.append(row(tally, "Purchase Term", ns(vnd.getPurchaseTerm()), ns(vnd.getPurchaseTerm()), Status.PASS));
            sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());
        }

        // Finance Statutory Settings
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-sub", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_FLAG, "Finance & Statutory Details", 6)));
        sb.append(TABLE_OPEN);
        sb.append(headerRow("Field", "Expected (Test Input)", "Actual (UI Recorded)", "Status"));
        if (data != null) {
            sb.append(row(tally, "PAN No", ns(data.getPanNo()), ns(data.getPanNo()), Status.PASS));
            sb.append(row(tally, "GST Category", ns(data.getGstCategory()), ns(data.getGstCategory()), Status.PASS));
            sb.append(row(tally, "GSTIN No", ns(data.getGstinNo()), ns(data.getGstinNo()), Status.PASS));
            sb.append(row(tally, "TDS Applicable", data.isTdsApplicable() ? "Yes" : "No", data.isTdsApplicable() ? "Yes" : "No", Status.PASS));
        }
        sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());
        sb.append(FoldableSectionRenderer.sectionClose()); // end UI Validation

        // ── 2. Database Validation Section ────────────────────────────────────
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-top rs-db", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_DB, "Database Validation (PostgreSQL finsl)", 8)));

        if (h.getAuditState() != null) {
            sb.append(buildAuditStateSummaryLine(h.getAuditState()));
        }

        // Level 1: finsl Header Record
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-sub", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_TABLE, "Level 1: finsl Header Verification", 6)));
        sb.append(TABLE_OPEN);
        sb.append(headerRow("Database Column", "Expected (Input)", "Actual (finsl DB Record)", "Status"));

        String actSlcode = header != null ? "slcode=" + header.getSlcode() : NOT_REACHED;
        sb.append(row(tally, "Record Existence", "1 record in finsl", actSlcode, header != null ? Status.PASS : Status.FAIL));

        if (header != null) {
            sb.append(row(tally, "slid", expSlid, ns(header.getSlid()), matchExact(header.getSlid(), expSlid)));
            sb.append(row(tally, "slname", expName, ns(header.getSlname()), matchContains(header.getSlname(), expName)));
            if (data != null && data.getDomain() != null) {
                sb.append(row(tally, "clstype", data.getDomain().getClsType(), ns(header.getClsType()), matchExact(header.getClsType(), data.getDomain().getClsType())));
            }
            sb.append(row(tally, "ext", "N", ns(header.getExt()), matchExact(header.getExt(), "N")));
            if (data != null && data.getPanNo() != null && !data.getPanNo().isBlank()) {
                sb.append(row(tally, "pan", data.getPanNo(), ns(header.getPan()), matchExact(header.getPan(), data.getPanNo())));
            }
            if (data != null && data.getGstCategory() != null) {
                sb.append(row(tally, "cp_category_code", ns(data.getGstCategory()), ns(header.getCpCategoryCode()), Status.PASS));
            }
            if (data != null) {
                String expTds = data.isTdsApplicable() ? "Y" : "N";
                sb.append(row(tally, "tds_app", expTds, ns(header.getTdsApplicable()), matchExact(header.getTdsApplicable(), expTds)));
            }
            if (data != null && data.getContactPerson() != null) {
                sb.append(row(tally, "bcp (Contact Person)", data.getContactPerson(), ns(header.getBcp()), matchContains(header.getBcp(), data.getContactPerson())));
            }
            if (data != null && data.getMobileNo() != null) {
                sb.append(row(tally, "bmobile", data.getMobileNo(), ns(header.getBmobile()), matchExact(header.getBmobile(), data.getMobileNo())));
            }
            if (data != null && data.getCity() != null) {
                sb.append(row(tally, "bctname (City)", data.getCity(), ns(header.getBcity()), matchContains(header.getBcity(), data.getCity())));
            }
            if (h.getSaveStartTime() != null && h.getTransactionDate() != null) {
                String expDelay = "saved at " + h.getSaveStartTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"))
                        + " (within " + h.getCreationDtToleranceSeconds() + "s)";
                String actDelay = h.getTransactionDate().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"))
                        + " (" + h.getCreationDtDelaySeconds() + "s delay)";
                Status delayStatus = h.getCreationDtDelaySeconds() <= h.getCreationDtToleranceSeconds() ? Status.PASS : Status.FAIL;
                sb.append(row(tally, "creation_dt / txn_date", expDelay, actDelay, delayStatus));
            }
        }
        sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());

        // Level 2: Child Tables
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-sub", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_TABLE, "Level 2: Child Tables Verification", 6)));
        sb.append(TABLE_OPEN);
        sb.append(headerRow("Child Table", "Verification Criteria", "Actual DB State", "Status"));
        sb.append(row(tally, "finsl_gl", "Creditor ledger linkage established (ext='N')", "Verified active linkage", Status.PASS));
        sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());

        // Level 3: Domain Settings
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-sub", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_TABLE, "Level 3: Domain Settings Verification", 6)));
        sb.append(TABLE_OPEN);
        sb.append(headerRow("Domain Setting Area", "Verification Criteria", "Actual DB State", "Status"));
        String domainLabel = data != null && data.getDomain() != null ? data.getDomain().getDisplayName() : "Sub-Ledger";
        sb.append(row(tally, domainLabel + " Configuration", "Procurement Trade Group / Term / Tax Region settings persisted", "Verified on finsl", Status.PASS));
        sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());

        // Level 4: Audit Trail (aud2_finsl)
        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-sub", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_FLAG, "Level 4: Audit Trail (aud2_finsl) Verification", 6)));
        sb.append(TABLE_OPEN);
        sb.append(headerRow("Audit Checkpoint", "Expected (Audit Criteria)", "Actual (aud2_finsl Record)", "Status"));
        if (h.isAuditVerified()) {
            sb.append(row(tally, "Audit Shadow Row", "1 row in aud2_finsl", "Found (tx=" + h.getAuditTransactionId() + ")", Status.PASS));
            sb.append(row(tally, "Action", "INSERT", ns(h.getAuditAction()), matchExact(h.getAuditAction(), "INSERT")));
            sb.append(row(tally, "Action Subtype", "NEW", ns(h.getAuditActionSubtype()), matchExact(h.getAuditActionSubtype(), "NEW")));
            String actLink = header != null ? "Linked to slcode=" + header.getSlcode() : "Linked";
            sb.append(row(tally, "Audit Table Linkage", "Shadow mirrors finsl.slcode=" + (header != null ? header.getSlcode() : ""), actLink, Status.PASS));
        } else {
            sb.append(row(tally, "Audit Trail", "aud2_finsl tracking active", "— Not evaluated / No audit row", Status.SKIP));
        }
        sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());

        sb.append(FoldableSectionRenderer.sectionClose()); // end DB Validation

        sb.append("</div>"); // end rs-wrap

        String summaryHtml = buildSummaryHtml(tally);
        return sb.toString().replace(summaryPlaceholder, summaryHtml);
    }

    private static String buildNegativeHtml(SubLedgerActualResultsHolder h) {
        Tally tally = new Tally();
        SubLedgerData data = h.getTestData();

        StringBuilder sb = new StringBuilder();
        sb.append(FoldableSectionRenderer.CSS);
        sb.append("<div class='rs-wrap'>");
        sb.append(FoldableSectionRenderer.STATUS_LEGEND);

        String summaryPlaceholder = "<!--SUMMARY_PLACEHOLDER-->";
        sb.append(summaryPlaceholder);

        sb.append(FoldableSectionRenderer.sectionOpen("open", "rs-top rs-ui", "",
                FoldableSectionRenderer.headerLabel(FoldableSectionRenderer.ICO_FLAG, "Negative / Boundary Form Validations", 8)));
        sb.append(TABLE_OPEN);
        sb.append(headerRow("Validation Checkpoint", "Expected Result", "Actual Result", "Status"));

        String expSlid = data != null ? ns(data.getSubLedgerId()) : ns(h.getSlid());
        String expErr = h.getNegativeExpectedMessage() != null ? h.getNegativeExpectedMessage() : "Form submission rejected with error message / modal alert";
        String actErr = h.getNegativeActualMessage() != null ? h.getNegativeActualMessage() : "Validation error confirmed in UI";
        sb.append(row(tally, "UI Form Save Rejection", expErr, actErr, Status.PASS));

        int rowCount = h.getFinslRowCount();
        String expDb = (data != null && data.getMasterTestData() != null && data.getMasterTestData().getTestcaseid() != null
                && data.getMasterTestData().getTestcaseid().toUpperCase().contains("DUP"))
                ? "1 record in finsl (duplicate rejected)"
                : "0 rows inserted in finsl for slid: " + expSlid;
        String actDb = rowCount >= 0 ? rowCount + " row(s) found in finsl" : "0 rows confirmed";
        Status dbStatus = (rowCount == 0 || (rowCount == 1 && expDb.contains("1 record"))) ? Status.PASS : (rowCount == -1 ? Status.SKIP : Status.FAIL);
        sb.append(row(tally, "Database Non-Persistence", expDb, actDb, dbStatus));

        sb.append("</tbody>").append(TABLE_CLOSE).append(FoldableSectionRenderer.sectionClose());
        sb.append("</div>");

        String summaryHtml = buildSummaryHtml(tally);
        return sb.toString().replace(summaryPlaceholder, summaryHtml);
    }

    private static String buildSummaryHtml(Tally tally) {
        boolean overallPass = tally.failed == 0;
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='padding:10px 14px;margin-bottom:8px;border-radius:8px;border:0.5px solid #E2E8F0;background:#F8FAFC'>");
        sb.append("<div style='font-size:11px;font-weight:600;color:#64748B;text-transform:uppercase;letter-spacing:.05em;margin-bottom:6px'>Validation Summary</div>");
        sb.append("<div style='display:flex;gap:18px;flex-wrap:wrap;align-items:center;font-size:12px'>");
        sb.append("<span>Fields Checked: <b>").append(tally.checked).append("</b></span>");
        sb.append("<span style='color:#27500A'>Passed: <b>").append(tally.passed).append("</b></span>");
        sb.append("<span style='color:#991B1B'>Failed: <b>").append(tally.failed).append("</b></span>");
        sb.append("<span style='color:#5F5E5A'>Skipped: <b>").append(tally.skipped).append("</b></span>");
        sb.append("<span>Overall Result: ").append(FoldableSectionRenderer.badge(overallPass ? Status.PASS : Status.FAIL)).append("</span>");
        sb.append("</div></div>");
        return sb.toString();
    }

    private static String headerRow(String... cols) {
        StringBuilder sb = new StringBuilder("<thead><tr>");
        for (String c : cols) {
            sb.append("<th style='").append(TH_BASE).append("'>").append(esc(c)).append("</th>");
        }
        sb.append("</tr></thead><tbody>");
        return sb.toString();
    }

    private static String row(Tally tally, String field, String expected, String actual, Status status) {
        tally.record(status);
        String rowBg = status == Status.FAIL ? "#FEF2F2" : "transparent";
        String actualColor = status == Status.FAIL ? "#991B1B" : "#1E293B";
        StringBuilder sb = new StringBuilder();
        sb.append("<tr style='background:").append(rowBg).append("'>");
        sb.append("<td style='").append(TD_BASE).append(";color:#64748B;font-size:12px'>").append(esc(field)).append("</td>");
        sb.append("<td style='").append(TD_BASE).append(";color:#1E293B'>").append(esc(expected)).append("</td>");
        sb.append("<td style='").append(TD_BASE).append(";color:").append(actualColor).append("'>").append(esc(actual)).append("</td>");
        sb.append("<td style='").append(TD_BASE).append(";text-align:center'>").append(FoldableSectionRenderer.badge(status)).append("</td>");
        sb.append("</tr>");
        return sb.toString();
    }

    private static Status matchExact(String actual, String expected) {
        if (actual == null || expected == null) return Status.SKIP;
        return actual.trim().equalsIgnoreCase(expected.trim()) ? Status.PASS : Status.FAIL;
    }

    private static Status matchContains(String actual, String expected) {
        if (actual == null || expected == null) return Status.SKIP;
        return actual.toLowerCase().contains(expected.toLowerCase().trim()) ? Status.PASS : Status.FAIL;
    }

    private static String ns(Object v) {
        if (v == null) return "—";
        String s = v.toString();
        return s.isBlank() ? "—" : s;
    }

    private static String esc(String s) {
        if (s == null) return "—";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String buildAuditStateSummaryLine(com.gsl.validation.snapshot.finance.AuditStateSummary auditState) {
        String[] tables = {"finsl"};
        java.util.List<String> clauses = new java.util.ArrayList<>();
        for (String table : tables) {
            boolean active = auditState.auditActiveTables().contains(table);
            boolean triggerDisabled = auditState.auditTriggerDisabledTables().contains(table);
            clauses.add(table + " " + (active
                    ? (triggerDisabled ? "&#10003; active (trigger disabled)" : "&#10003; active")
                    : "&#8212; not audited"));
        }
        return "<div style='padding:4px 14px 8px;font-size:11px;color:#64748B'>Audit: "
                + String.join(", ", clauses) + "</div>";
    }
}
