package com.gsl.reports.master;

import com.gsl.reports.contract.DomainReporter;
import com.gsl.reports.contract.TestResultsAccumulator;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerScenarioType;

import java.util.Arrays;

/**
 * Sub-Ledger (Vendor, Customer, Others, Employees) domain plug-in for the universal reporting registry.
 * Builds scenario-aware Extent titles and structured rich-name tokens per
 * {@code TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md} Part 1.
 */
public final class SubLedgerDomainReporter implements DomainReporter {

    @Override
    public boolean supports(Object[] params) {
        if (params == null || params.length == 0) return false;
        return Arrays.stream(params).anyMatch(p -> p instanceof SubLedgerData);
    }

    @Override
    public Object extractTestData(Object[] params) {
        if (params == null || params.length == 0) return null;
        return Arrays.stream(params)
                .filter(p -> p instanceof SubLedgerData)
                .findFirst()
                .orElse(null);
    }

    @Override
    public String buildSentence(Object testData) {
        if (testData instanceof SubLedgerData sd) {
            SubLedgerScenarioType<?, ?, ?> scenario = sd.getScenarioType();
            if (scenario != null && scenario.description() != null && !scenario.description().isBlank()) {
                return scenario.description();
            }
            String entity = sd.getDomain() != null ? sd.getDomain().getDisplayName() : "Sub-Ledger";
            String id = sd.getSubLedgerId() != null ? sd.getSubLedgerId() : "—";
            String name = sd.getSubLedgerName() != null ? sd.getSubLedgerName() : "—";
            return "Verify that " + entity + " — " + id + " (" + name + ") is created successfully.";
        }
        return null;
    }

    @Override
    public String buildRichName(Object testData) {
        if (testData instanceof SubLedgerData sd) {
            SubLedgerScenarioType<?, ?, ?> scenario = sd.getScenarioType();
            if (scenario != null) {
                String tabs = scenario.tabs().isEmpty() ? "—" : String.join(",", scenario.tabs());
                return "Kind:" + scenario.kind().name()
                        + " | Cov:" + scenario.coverage().name()
                        + " | Tabs:" + tabs;
            }
            if (sd.getMasterTestData() != null && sd.getMasterTestData().getTestcasename() != null) {
                String tcName = sd.getMasterTestData().getTestcasename();
                if (!tcName.isBlank() && !tcName.equalsIgnoreCase("createVendor")) {
                    return tcName;
                }
            }
        }
        return null;
    }

    @Override
    public TestResultsAccumulator getAccumulator() {
        return SubLedgerActualResultsHolder.get();
    }

    @Override
    public void onTestSuccess(TestResultsAccumulator accumulator) {
        try {
            SubLedgerActualResultsLogger.flushToReport();
        } finally {
            accumulator.resetAccumulator();
        }
    }

    @Override
    public void onTestFailure(TestResultsAccumulator accumulator) {
        try {
            SubLedgerActualResultsLogger.flushToReport();
        } finally {
            accumulator.resetAccumulator();
        }
    }
}
