package com.gsl.reports;

import com.gsl.config.ConfigFactory;
import com.gsl.reports.master.SubLedgerTestDataTreeBuilder;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the hierarchical foldable Test Data tree and Expected Results table for Sub-Ledger
 * master creation scenarios into Extent Reports before UI execution steps begin.
 */
public final class SubLedgerExtentDescriptionLogger {

    private SubLedgerExtentDescriptionLogger() {}

    public static void log(SubLedgerData data) {
        if (data == null || !ExtentManager.hasTest()) {
            return;
        }

        String tcId = data.getMasterTestData() != null && data.getMasterTestData().getTestcaseid() != null
                ? data.getMasterTestData().getTestcaseid()
                : "MASTER-SL";

        String scenarioDesc = data.getScenarioType() != null
                ? data.getScenarioType().description()
                : (data.getMasterTestData() != null && data.getMasterTestData().getTestcasename() != null
                        ? data.getMasterTestData().getTestcasename()
                        : "Sub-Ledger Master Creation");

        // ── 1. Hierarchical Foldable Test Data Box ────────────────────────────
        String dataSourceMode = ConfigFactory.getConfig().testDataSource();
        List<TestDataNode> nodes = SubLedgerTestDataTreeBuilder.build(data, tcId, dataSourceMode);
        String html = TestDataTreeRenderer.renderHtml("Test Data — " + tcId, nodes);
        if (html != null && !html.isBlank()) {
            ExtentLogger.infoHtml(html);
        }

        // ── 2. Expected Results Table ─────────────────────────────────────────
        boolean isNegative = data.isNegativeScenario() || tcId.toUpperCase().contains("NEG");
        List<String[]> expRows = new ArrayList<>();
        expRows.add(new String[]{"Validation Checkpoint", "Expected Result"});
        if (isNegative) {
            String msg = data.getScenarioType() != null && data.getScenarioType().getNegativeValidation() != null
                    ? data.getScenarioType().getNegativeValidation().expectedSummary()
                    : "Validation error modal / tooltip displayed on form save attempt";
            expRows.add(new String[]{"UI Validation", msg});
            expRows.add(new String[]{"L1 Existence", "No record inserted in 'finsl' with slid = '" + nullSafe(data.getSubLedgerId()) + "'"});
            expRows.add(new String[]{"L4 Negative Isolation", "Database state unchanged; record count remains zero for invalid ID"});
        } else {
            expRows.add(new String[]{"UI Submission", "Form saved successfully and master modal window closed without error"});
            expRows.add(new String[]{"L1 Existence", "Record exists in 'finsl' matching slid = '" + nullSafe(data.getSubLedgerId()) + "' and slname = '" + nullSafe(data.getSubLedgerName()) + "'"});
            expRows.add(new String[]{"L2 Attributes", "Correct clscode, glcode, pan, cptype, and tds_app saved in 'finsl'"});
            expRows.add(new String[]{"L3 Temporal", "Row 'createdon' timestamp is greater than or equal to test save initiation time"});
        }

        String[][] expTable = expRows.toArray(new String[0][]);
        ExtentLogger.infoLabeledTable("Expected Results — " + tcId, expTable);

        Log.info("[SubLedgerExtentLogger] Logged hierarchical Test Data & Expected Results for {} ({}: {})",
                tcId, data.getDomain(), data.getSubLedgerId());
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
