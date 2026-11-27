package com.gsl.testdata.dto;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.MasterTestData;

import java.util.List;

/**
 * Common data contract for all Sub-Ledger test data DTOs
 * (Vendor, Customer, Sub Ledger - Others, Sub Ledger - Employees, Channel).
 *
 * <p>Enables uniform reporting and workflow execution across all Sub-Ledger variants,
 * mirroring {@link VoucherReportData} for Finance vouchers.
 */
public interface SubLedgerData {

    SubLedgerDomain getDomain();

    default com.gsl.utils.dataprovider.fixture.master.SubLedgerScenarioType<?, ?, ?> getScenarioType() {
        return null;
    }

    /** Returns true if this data belongs to an expected negative validation scenario. */
    default boolean isNegativeScenario() {
        return getScenarioType() != null && getScenarioType().isNegative();
    }

    /** Returns true if this data belongs to a pre-existing duplicate ID scenario (VR-03). */
    default boolean isDuplicateScenario() {
        return getScenarioType() != null && getScenarioType().isDuplicate();
    }

    MasterTestData getMasterTestData();

    List<String> getDbGatheringLog();

    // ─── Common Header Getters ────────────────────────────────────────────────
    String getSubLedgerId();

    String getSubLedgerName();

    String getAlias();

    // ─── Common General & Class Getters ───────────────────────────────────────
    String getClassName();

    String getArApLedger();

    // ─── Common Billing / Communication Getters ───────────────────────────────
    String getContactPerson();

    String getMobileNo();

    String getAddress();

    String getCity();

    String getPincode();

    default String getEmail() {
        return null;
    }

    default String getDistrict() {
        return null;
    }

    default String getOfficeNo1() {
        return null;
    }

    default String getOfficeNo2() {
        return null;
    }

    default String getOfficeNo3() {
        return null;
    }

    default String getResidenceNo() {
        return null;
    }

    default String getFaxNo() {
        return null;
    }

    default String getAlternativeEmail() {
        return null;
    }

    default String getWebsite() {
        return null;
    }

    default String getProductType() {
        return null;
    }

    default String getBrandName() {
        return null;
    }

    default String getDirectorOwnerName() {
        return null;
    }

    default String getTransporterName() {
        return null;
    }

    default String getRemarks() {
        return null;
    }

    default boolean isShippingSameAsBilling() {
        return true;
    }

    // ─── Common Finance Statutory Getters ─────────────────────────────────────
    default boolean isPanAvailable() {
        return true;
    }

    String getPanNo();

    String getGstCategory();

    String getGstinNo();

    default String getGstState() {
        return null;
    }

    default String getCinNo() {
        return null;
    }

    default String getTaxpayerType() {
        return null;
    }

    default String getGstinStatus() {
        return null;
    }

    default String getGstinVerifiedOn() {
        return null;
    }

    default String getTransporterId() {
        return null;
    }

    default String getVatNo() {
        return null;
    }

    default String getCstNo() {
        return null;
    }

    default String getExciseNo() {
        return null;
    }

    default String getServiceTaxNo() {
        return null;
    }

    default String getServiceTaxCategory() {
        return null;
    }

    default String getSsiNo() {
        return null;
    }

    default String getGstinDate() {
        return null;
    }

    default String getVatDate() {
        return null;
    }

    default String getCstDate() {
        return null;
    }

    default String getExciseDate() {
        return null;
    }

    default String getServiceTaxDate() {
        return null;
    }

    default String getMicroSmallEstdNo() {
        return null;
    }

    default java.util.List<com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry> getTransactLedgers() {
        return java.util.Collections.emptyList();
    }

    default java.util.List<com.gsl.pages.pagecomponent.Common.subledger.finance.TdsRowEntry> getTdsRows() {
        return java.util.Collections.emptyList();
    }

    default boolean isAllowCashDiscount() {
        return false;
    }

    default boolean isEnableBaleWiseQty() {
        return false;
    }

    default String getBankName() {
        return null;
    }

    default String getBankAccountNo() {
        return null;
    }

    default String getBankIfscCode() {
        return null;
    }

    default String getBankMicrCode() {
        return null;
    }

    default String getBankRtgsCode() {
        return null;
    }

    default String getBankChequeLabel() {
        return null;
    }

    default String getPurchaseLedger() {
        return null;
    }

    default String getPurchaseReturnLedger() {
        return null;
    }

    boolean isTdsApplicable();

    default String getTdsSource() {
        return null;
    }

    default String getTdsSection() {
        return null;
    }

    default String getApplyPct() {
        return null;
    }

    default String getMarkdownOnItem() {
        return null;
    }

    default String getPriceRoundOff() {
        return null;
    }

    default String getPriceMultiplesOf() {
        return null;
    }
}
