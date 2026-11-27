package com.tests.API;

import com.gsl.validation.ValidationSwitches;
import com.gsl.validation.ValidationSwitches.Mode;
import com.gsl.validation.api.ApiCheckRow;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ValidationSwitchesUnitTest {

    @Test
    public void auditOnlyMeansTheFeatureFilterIsExactlyAudit() {
        Assert.assertTrue(ValidationSwitches.auditOnly(java.util.Set.of(com.gsl.enums.AppFeature.AUDIT)));
        Assert.assertFalse(ValidationSwitches.auditOnly(java.util.Set.of()), "no feature filter is a normal run");
        Assert.assertFalse(ValidationSwitches.auditOnly(java.util.Set.of(com.gsl.enums.AppFeature.AUDIT, com.gsl.enums.AppFeature.LIST_VIEW)));
        Assert.assertFalse(ValidationSwitches.auditOnly(java.util.Set.of(com.gsl.enums.AppFeature.APPROVAL)));
    }

    @Test
    public void auditOnlyFollowsTheFwFeatureProperty() {
        String old = System.getProperty("fw.feature");
        try {
            System.setProperty("fw.feature", "AUDIT");
            Assert.assertTrue(ValidationSwitches.auditOnly());
            System.setProperty("fw.feature", "audit,list_view");
            Assert.assertFalse(ValidationSwitches.auditOnly());
            System.setProperty("fw.feature", "NOPE");
            Assert.assertFalse(ValidationSwitches.auditOnly(), "an invalid value must not break validation calls");
            System.clearProperty("fw.feature");
            Assert.assertFalse(ValidationSwitches.auditOnly());
        } finally {
            if (old == null) System.clearProperty("fw.feature"); else System.setProperty("fw.feature", old);
        }
    }

    @Test
    public void auditEnabledDefaultsToYesAndUiIsOffInAuditOnlyRuns() {
        Assert.assertTrue(ValidationSwitches.auditEnabled());
        String old = System.getProperty("fw.feature");
        try {
            System.setProperty("fw.feature", "AUDIT");
            Assert.assertFalse(ValidationSwitches.run(ValidationSwitches.Area.UI));
        } finally {
            if (old == null) System.clearProperty("fw.feature"); else System.setProperty("fw.feature", old);
        }
    }

    @Test
    public void frameworkNoForcesOff() {
        Assert.assertEquals(ValidationSwitches.mode(false, true), Mode.OFF);
        Assert.assertEquals(ValidationSwitches.mode(false, false), Mode.OFF);
    }

    @Test
    public void frameworkYesReportYesIsFull() {
        Assert.assertEquals(ValidationSwitches.mode(true, true), Mode.FULL);
    }

    @Test
    public void frameworkYesReportNoIsFailuresOnly() {
        Assert.assertEquals(ValidationSwitches.mode(true, false), Mode.FAILURES_ONLY);
    }

    @Test
    public void rowGroupsSplitLineLabels() {
        ApiCheckRow line = ApiCheckRow.of("Line 2 payment mode", "H", "H", true);
        Assert.assertEquals(line.group(), "Row 2");
        Assert.assertEquals(line.check(), "payment mode");
        ApiCheckRow doc = ApiCheckRow.of("Document date", "a", "b", false);
        Assert.assertEquals(doc.group(), "Document");
        Assert.assertEquals(doc.check(), "Document date");
        ApiCheckRow added = ApiCheckRow.of("Added line GL", "x", "x", true);
        Assert.assertEquals(added.group(), "Added line");
        Assert.assertEquals(added.check(), "GL");
    }

    @Test
    public void apiLevelDefaultsToBlockingAndEverythingFailsTheTest() {
        Assert.assertEquals(ValidationSwitches.apiLevel(), com.gsl.validation.ApiValidationLevel.BLOCKING);
        Assert.assertEquals(com.gsl.validation.ApiValidationLevel.parse(null), com.gsl.validation.ApiValidationLevel.BLOCKING);
        Assert.assertEquals(com.gsl.validation.ApiValidationLevel.parse("  "), com.gsl.validation.ApiValidationLevel.BLOCKING);
        for (com.gsl.validation.ApiValidationLevel.Severity sev : com.gsl.validation.ApiValidationLevel.Severity.values()) {
            Assert.assertTrue(com.gsl.validation.ApiValidationLevel.BLOCKING.blocks(sev), "BLOCKING must block " + sev);
        }
    }

    @Test
    public void apiLevelStagedBlocksOnlyCoreAndReportOnlyBlocksNothing() {
        var staged = com.gsl.validation.ApiValidationLevel.parse("staged");
        Assert.assertTrue(staged.blocks(com.gsl.validation.ApiValidationLevel.Severity.CORE));
        Assert.assertFalse(staged.blocks(com.gsl.validation.ApiValidationLevel.Severity.DETAIL));
        var reportOnly = com.gsl.validation.ApiValidationLevel.parse("report-only");
        Assert.assertEquals(reportOnly, com.gsl.validation.ApiValidationLevel.REPORT_ONLY);
        Assert.assertFalse(reportOnly.blocks(com.gsl.validation.ApiValidationLevel.Severity.CORE));
        Assert.assertFalse(reportOnly.blocks(com.gsl.validation.ApiValidationLevel.Severity.DETAIL));
    }

    @Test(expectedExceptions = IllegalArgumentException.class, expectedExceptionsMessageRegExp = ".*validation.api.level='lenient' is invalid.*")
    public void apiLevelRejectsAnUnknownValueInsteadOfSilentlyRelaxing() {
        com.gsl.validation.ApiValidationLevel.parse("lenient");
    }

    @Test
    public void anApiOnlyRunNeedsNoBrowserHealthCheck() {
        String old = System.getProperty("fw.type");
        try {
            System.setProperty("fw.type", "API");
            Assert.assertTrue(com.gsl.reports.PreSuiteHealthCheck.apiOnlyRun(), "-Dfw.type=API selects only API tests");
            System.clearProperty("fw.type");
            Assert.assertFalse(com.gsl.reports.PreSuiteHealthCheck.apiOnlyRun(), "no filter means UI tests may run, so the browser is checked");
            System.setProperty("fw.type", "NOPE");
            Assert.assertFalse(com.gsl.reports.PreSuiteHealthCheck.apiOnlyRun(), "an invalid value must not break the health check");
        } finally {
            if (old == null) System.clearProperty("fw.type"); else System.setProperty("fw.type", old);
        }
    }
}
