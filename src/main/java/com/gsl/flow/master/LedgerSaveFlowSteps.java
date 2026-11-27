package com.gsl.flow.master;

import com.gsl.pages.Finance.Setup.LedgerAdd;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.reports.StepSummaryBuffer;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.Selenium.WaitUtils;
import com.gsl.validation.db.master.LedgerDbValidator;
import org.testng.asserts.SoftAssert;

/**
 * Multi-step flow coordinator for Finance -> Ledger Add modal.
 */
public final class LedgerSaveFlowSteps {

    private LedgerSaveFlowSteps() {}

    public static void executePositiveCreate(MergedFinanceLedgerData data, LedgerAdd page) {
        StepExecutor.step("Fill Header (Name / Abbreviation)", () -> {
            page.setLedgerName(data.getLedgerName());
            page.setAbbreviation(data.getAbbreviation());
            StepSummaryBuffer.record("Header filled: Name=" + data.getLedgerName()
                    + ", Abbre=" + data.getAbbreviation());
        });

        StepExecutor.step("Fill General Tab", () -> {
            if (data.getGroupName() != null) page.selectGroup(data.getGroupName());
            if (data.getNature() != null) page.selectNature(data.getNature());
            page.setSubLedgerApplicable(data.isSubLedgerApplicable());
            page.setSiteApplicable(data.isSiteApplicable());

            if (data.getChequeLabel() != null && !data.getChequeLabel().isBlank()) page.setChequeLabel(data.getChequeLabel());
            if (data.getTdsSource() != null && !data.getTdsSource().isBlank()) page.selectTdsSource(data.getTdsSource());
            if (data.getCstNo() != null && !data.getCstNo().isBlank()) page.setCstNo(data.getCstNo());
            if (data.getLstNo() != null && !data.getLstNo().isBlank()) page.setLstNo(data.getLstNo());
            if (data.getPanNo() != null && !data.getPanNo().isBlank()) page.setPan(data.getPanNo());
            if (data.getInterestRate() != null && !data.getInterestRate().isBlank()) page.setInterestRate(data.getInterestRate());

            if (data.getContactPerson() != null && !data.getContactPerson().isBlank()) page.setContactPerson(data.getContactPerson());
            if (data.getMobileNo() != null && !data.getMobileNo().isBlank()) page.setMobileNo(data.getMobileNo());
            if (data.getAddress() != null && !data.getAddress().isBlank()) page.setAddress(data.getAddress());
            if (data.getCity() != null && !data.getCity().isBlank()) page.selectCity(data.getCity());
            if (data.getStdCode() != null && !data.getStdCode().isBlank()) page.setStdCode(data.getStdCode());
            if (data.getDistrict() != null && !data.getDistrict().isBlank()) page.setDistrict(data.getDistrict());
            if (data.getState() != null && !data.getState().isBlank()) page.setState(data.getState());
            if (data.getPincode() != null && !data.getPincode().isBlank()) page.setPinCode(data.getPincode());
            if (data.getCountry() != null && !data.getCountry().isBlank()) page.setCountry(data.getCountry());
            if (data.getPhoneNo1() != null && !data.getPhoneNo1().isBlank()) page.setPhoneNo1(data.getPhoneNo1());
            if (data.getPhoneNo2() != null && !data.getPhoneNo2().isBlank()) page.setPhoneNo2(data.getPhoneNo2());
            if (data.getPhoneNo3() != null && !data.getPhoneNo3().isBlank()) page.setPhoneNo3(data.getPhoneNo3());
            if (data.getFaxNo1() != null && !data.getFaxNo1().isBlank()) page.setFaxNo1(data.getFaxNo1());
            if (data.getFaxNo2() != null && !data.getFaxNo2().isBlank()) page.setFaxNo2(data.getFaxNo2());
            if (data.getEmail() != null && !data.getEmail().isBlank()) page.setEmail(data.getEmail());
            if (data.getWebsite() != null && !data.getWebsite().isBlank()) page.setWebsite(data.getWebsite());

            StepSummaryBuffer.record("General Tab filled (Group=" + data.getGroupName()
                    + ", Nature=" + (data.getNature() != null ? data.getNature().label() : "General")
                    + ", SLApp=" + data.isSubLedgerApplicable()
                    + ", SiteApp=" + data.isSiteApplicable()
                    + (data.getCity() != null ? ", City=" + data.getCity() : "")
                    + ")");
        });

        if (data.isSiteApplicable() && data.getApplicableSites() != null && !data.getApplicableSites().isEmpty()) {
            StepExecutor.step("Fill Applicable Sites Tab", () -> {
                page.assignApplicableSites(data.getApplicableSites());
                StepSummaryBuffer.record("Assigned Applicable Sites: " + String.join(", ", data.getApplicableSites()));
            });
        }

        StepExecutor.step("Click Save", () -> {
            page.clickSave();
            WaitUtils.waitForExtMask("After Save Ledger");
            StepSummaryBuffer.record("Ledger saved: " + data.getLedgerName());
        });

        SoftAssert softAssert = new SoftAssert();
        StepExecutor.step("Database Validation", () -> {
            LedgerDbValidator.validate(data, softAssert);
            ReportLogger.business("DB Validation completed for Ledger: " + data.getLedgerName());
        });

        softAssert.assertAll();
    }

    public static void executeNegativeCreate(MergedFinanceLedgerData data, LedgerAdd page) {
        StepExecutor.step("Fill Invalid/Incomplete Ledger & Save", () -> {
            if (data.getLedgerName() != null) page.setLedgerName(data.getLedgerName());
            if (data.getAbbreviation() != null) page.setAbbreviation(data.getAbbreviation());
            if (data.getGroupName() != null && !data.getGroupName().isBlank()) page.selectGroup(data.getGroupName());
            page.clickSave();
            StepSummaryBuffer.record("Negative Ledger validation triggered for " + data.getScenarioType());
        });
    }
}
