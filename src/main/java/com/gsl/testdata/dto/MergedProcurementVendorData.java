package com.gsl.testdata.dto;

import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.Procurement.Setup.Vendor.*;
import com.gsl.testdata.StampableInvocationData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Merged Procurement Vendor test data — the Vendor analogue of {@link MergedFinanceApVoucherData},
 * produced by {@code MergedProcVendorDataSupplier} (Excel mode via {@code ExcelVendorDataSource},
 * DB mode via {@code DbVendorDataSource}, API mode via {@code ApiVendorDataSource}).
 *
 * <p>Composes the individual tab/panel models:
 * <ul>
 *   <li>{@link #masterTestData}: Test case metadata and invocation parameters from MasterTestData</li>
 *   <li>{@link #headerInformation}: Header fields (Vendor ID, Vendor Name, Alias)</li>
 *   <li>{@link #generalInformation}: General tab (Company Type, Class, A/R Ledger, Address, City)</li>
 *   <li>{@link #procurementSettings}: Procurement tab (Tax Region, Trade Group, Purchase Term)</li>
 *   <li>{@link #salesSettings}: Sales tab (Trade Group, Sales Term, Credit Settings)</li>
 *   <li>{@link #financeSettings}: Finance tab (Statutory, Ledgers, TDS)</li>
 * </ul>
 *
 * <p>Implements {@link StampableInvocationData} so multi-invocation numbering is stamped
 * through {@code TestDataSource.stampInvocations}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MergedProcurementVendorData implements StampableInvocationData, SubLedgerData {

    private MasterTestData masterTestData;

    private VendorHeaderInformation headerInformation;

    private VendorGeneralInformation generalInformation;

    private VendorProcurementSettings procurementSettings;

    private VendorSalesSettings salesSettings;

    private VendorFinanceSettings financeSettings;

    private VendorProductionSettings productionSettings;

    // ─── Invocation metadata (StampableInvocationData) ─────────────────────────
    private int invocationIndex;
    private int totalInvocations;

    // ─── Future Edit / Delete lifecycle metadata ──────────────────────────────
    /** Existing Vendor ID (slid/slcode) to edit or delete in lifecycle tests. */
    private String existingVendorId;
    /** Active status ('Y'/'N') in finsl. */
    // ─── Scenario metadata (Scenario Enum / BiPredicate) ─────────────────────
    private com.gsl.utils.dataprovider.fixture.master.VendorScenarioType scenarioType;

    // ─── DB / Diagnostics metadata ───────────────────────────────────────────
    @Builder.Default
    private List<String> dbGatheringLog = new ArrayList<>();

    @Override
    public int getInvocationIndex() {
        return invocationIndex;
    }

    @Override
    public void setInvocationIndex(int invocationIndex) {
        this.invocationIndex = invocationIndex;
    }

    @Override
    public int getTotalInvocations() {
        return totalInvocations;
    }

    @Override
    public void setTotalInvocations(int totalInvocations) {
        this.totalInvocations = totalInvocations;
    }

    // ─── Convenience Delegation Methods ───────────────────────────────────────
    // Allows callers to either call data.getHeaderInformation().getVendorId()
    // or data.getVendorId(), preserving clean code and backward compatibility.

    public String getTestCaseId() {
        if (masterTestData != null && masterTestData.getTestcaseid() != null) {
            return masterTestData.getTestcaseid();
        }
        if (headerInformation != null) return headerInformation.getTestCaseId();
        return null;
    }

    @Override
    public com.gsl.enums.SubLedgerDomain getDomain() {
        return com.gsl.enums.SubLedgerDomain.VENDOR;
    }

    @Override
    public String getSubLedgerId() {
        return getVendorId();
    }

    @Override
    public String getSubLedgerName() {
        return getVendorName();
    }

    public String getVendorId() {
        return headerInformation != null ? headerInformation.getVendorId() : null;
    }

    public String getVendorName() {
        return headerInformation != null ? headerInformation.getVendorName() : null;
    }

    public String getAlias() {
        return headerInformation != null ? headerInformation.getAlias() : null;
    }

    public String getCompanyType() {
        return generalInformation != null ? generalInformation.getCompanyType() : "Others";
    }

    public String getIndustryType() {
        return generalInformation != null ? generalInformation.getIndustryType() : "Others";
    }

    public String getClassName() {
        return generalInformation != null ? generalInformation.getClassName() : null;
    }

    public String getArLedger() {
        return generalInformation != null ? generalInformation.getArLedger() : null;
    }

    @Override
    public String getArApLedger() {
        return getArLedger();
    }

    public String getContactPerson() {
        return generalInformation != null ? generalInformation.getContactPerson() : null;
    }

    public String getMobileNo() {
        return generalInformation != null ? generalInformation.getMobileNo() : null;
    }

    public String getAddress() {
        return generalInformation != null ? generalInformation.getAddress() : null;
    }

    public String getCity() {
        return generalInformation != null ? generalInformation.getCity() : null;
    }

    public String getPincode() {
        return generalInformation != null ? generalInformation.getPincode() : null;
    }

    @Override
    public String getEmail() {
        return generalInformation != null ? generalInformation.getEmail() : null;
    }

    public String getTaxRegion() {
        return procurementSettings != null ? procurementSettings.getTaxRegion() : null;
    }

    public String getTradeGroup() {
        return procurementSettings != null ? procurementSettings.getTradeGroup() : null;
    }

    public String getPurchaseTerm() {
        return procurementSettings != null ? procurementSettings.getPurchaseTerm() : null;
    }

    public String getPurchaseLedger() {
        return financeSettings != null ? financeSettings.getPurchaseLedger() : null;
    }

    public boolean isPanAvailable() {
        return financeSettings != null && financeSettings.isPanAvailableBool();
    }

    public String getPanNo() {
        return financeSettings != null ? financeSettings.getPanNo() : null;
    }

    public String getGstCategory() {
        return financeSettings != null ? financeSettings.getGstCategory() : "Unregistered";
    }

    public String getGstinNo() {
        return financeSettings != null ? financeSettings.getGstinNo() : null;
    }

    public boolean isTdsApplicable() {
        return financeSettings != null && financeSettings.isTdsApplicableBool();
    }

    public String getTdsSource() {
        return financeSettings != null ? financeSettings.getTdsSource() : null;
    }

    public String getTdsSection() {
        return financeSettings != null ? financeSettings.getTdsSection() : null;
    }

    public String getDistrict() {
        return generalInformation != null ? generalInformation.getDistrict() : null;
    }

    public String getOfficeNo1() {
        return generalInformation != null ? generalInformation.getOfficeNo1() : null;
    }

    @Override
    public String getOfficeNo2() {
        return generalInformation != null ? generalInformation.getOfficeNo2() : null;
    }

    @Override
    public String getOfficeNo3() {
        return generalInformation != null ? generalInformation.getOfficeNo3() : null;
    }

    @Override
    public String getResidenceNo() {
        return generalInformation != null ? generalInformation.getResidenceNo() : null;
    }

    @Override
    public String getFaxNo() {
        return generalInformation != null ? generalInformation.getFaxNo() : null;
    }

    @Override
    public String getAlternativeEmail() {
        return generalInformation != null ? generalInformation.getAlternativeEmail() : null;
    }

    public String getWebsite() {
        return generalInformation != null ? generalInformation.getWebsite() : null;
    }

    public String getProductType() {
        return generalInformation != null ? generalInformation.getProductType() : null;
    }

    public String getBrandName() {
        return generalInformation != null ? generalInformation.getBrandName() : null;
    }

    public String getDirectorOwnerName() {
        return generalInformation != null ? generalInformation.getDirectorOwnerName() : null;
    }

    public String getTransporterName() {
        return generalInformation != null ? generalInformation.getTransporterName() : null;
    }

    public String getRemarks() {
        return generalInformation != null ? generalInformation.getRemarks() : null;
    }

    public boolean isShippingSameAsBilling() {
        return generalInformation == null || generalInformation.isShippingSameAsBilling();
    }

    public String getCinNo() {
        return financeSettings != null ? financeSettings.getCinNo() : null;
    }

    @Override
    public String getTaxpayerType() {
        return financeSettings != null ? financeSettings.getTaxpayerType() : null;
    }

    @Override
    public String getGstinStatus() {
        return financeSettings != null ? financeSettings.getGstinStatus() : null;
    }

    @Override
    public String getGstinVerifiedOn() {
        return financeSettings != null ? financeSettings.getGstinVerifiedOn() : null;
    }

    @Override
    public String getTransporterId() {
        return financeSettings != null ? financeSettings.getTransporterId() : null;
    }

    @Override
    public String getVatNo() {
        return financeSettings != null ? financeSettings.getVatNo() : null;
    }

    @Override
    public String getCstNo() {
        return financeSettings != null ? financeSettings.getCstNo() : null;
    }

    @Override
    public String getExciseNo() {
        return financeSettings != null ? financeSettings.getExciseNo() : null;
    }

    @Override
    public String getServiceTaxNo() {
        return financeSettings != null ? financeSettings.getServiceTaxNo() : null;
    }

    @Override
    public String getServiceTaxCategory() {
        return financeSettings != null ? financeSettings.getServiceTaxCategory() : null;
    }

    @Override
    public String getSsiNo() {
        return financeSettings != null ? financeSettings.getSsiNo() : null;
    }

    @Override
    public java.util.List<com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry> getTransactLedgers() {
        return financeSettings != null && financeSettings.getTransactLedgers() != null ? financeSettings.getTransactLedgers() : java.util.Collections.emptyList();
    }

    @Override
    public java.util.List<com.gsl.pages.pagecomponent.Common.subledger.finance.TdsRowEntry> getTdsRows() {
        return financeSettings != null && financeSettings.getTdsRows() != null ? financeSettings.getTdsRows() : java.util.Collections.emptyList();
    }

    public String getBankName() {
        return financeSettings != null ? financeSettings.getBankName() : null;
    }

    public String getBankAccountNo() {
        return financeSettings != null ? financeSettings.getBankAccountNo() : null;
    }

    public String getBankIfscCode() {
        return financeSettings != null ? financeSettings.getBankIfscCode() : null;
    }

    public String getBankMicrCode() {
        return financeSettings != null ? financeSettings.getBankMicrCode() : null;
    }

    public String getBankRtgsCode() {
        return financeSettings != null ? financeSettings.getBankRtgsCode() : null;
    }

    public String getBankChequeLabel() {
        return financeSettings != null ? financeSettings.getBankChequeLabel() : null;
    }

    @Override
    public String getPurchaseReturnLedger() {
        return financeSettings != null ? financeSettings.getPurchaseReturnLedger() : null;
    }

    @Override
    public String getGstinDate() {
        return financeSettings != null ? financeSettings.getGstinDate() : null;
    }

    @Override
    public String getVatDate() {
        return financeSettings != null ? financeSettings.getVatDate() : null;
    }

    @Override
    public String getCstDate() {
        return financeSettings != null ? financeSettings.getCstDate() : null;
    }

    @Override
    public String getExciseDate() {
        return financeSettings != null ? financeSettings.getExciseDate() : null;
    }

    @Override
    public String getServiceTaxDate() {
        return financeSettings != null ? financeSettings.getServiceTaxDate() : null;
    }

    @Override
    public String getMicroSmallEstdNo() {
        return financeSettings != null ? financeSettings.getMicroSmallEstdNo() : null;
    }

    public String getRspMarkupPct() {
        return procurementSettings != null ? procurementSettings.getRspMarkupPct() : null;
    }

    public String getRspRoundOff() {
        return procurementSettings != null ? procurementSettings.getRspRoundOff() : null;
    }

    public String getRspMultiplesOf() {
        return procurementSettings != null ? procurementSettings.getRspMultiplesOf() : null;
    }

    public String getWspMarkupPct() {
        return procurementSettings != null ? procurementSettings.getWspMarkupPct() : null;
    }

    public String getWspRoundOff() {
        return procurementSettings != null ? procurementSettings.getWspRoundOff() : null;
    }

    public String getWspMultiplesOf() {
        return procurementSettings != null ? procurementSettings.getWspMultiplesOf() : null;
    }

    public String getBasicPriceOption() {
        return procurementSettings != null ? procurementSettings.getBasicPriceOption() : null;
    }

    public String getApplyPct() {
        return procurementSettings != null ? procurementSettings.getApplyPct() : null;
    }

    public String getMarkdownOnItem() {
        return procurementSettings != null ? procurementSettings.getMarkdownOnItem() : null;
    }

    public String getPriceRoundOff() {
        return procurementSettings != null ? procurementSettings.getPriceRoundOff() : null;
    }

    public String getPriceMultiplesOf() {
        return procurementSettings != null ? procurementSettings.getPriceMultiplesOf() : null;
    }

    public String getPurchaseForm() {
        return procurementSettings != null ? procurementSettings.getPurchaseForm() : null;
    }

    public String getDueDateBasis() {
        return procurementSettings != null ? procurementSettings.getDueDateBasis() : null;
    }

    public boolean isAllowConsignment() {
        return procurementSettings != null && procurementSettings.isAllowConsignment();
    }

    public String getPoCurrency() {
        return procurementSettings != null ? procurementSettings.getPoCurrency() : null;
    }

    public String getDeliverWithinDays() {
        return procurementSettings != null ? procurementSettings.getDeliverWithinDays() : null;
    }

    public String getBufferTimeDays() {
        return procurementSettings != null ? procurementSettings.getBufferTimeDays() : null;
    }

    public String getPoLimitAmount() {
        return procurementSettings != null ? procurementSettings.getPoLimitAmount() : null;
    }

    public boolean isLogisticsApplicable() {
        return procurementSettings != null && procurementSettings.isLogisticsApplicable();
    }

    public boolean isGateEntryApplicable() {
        return procurementSettings != null && procurementSettings.isGateEntryApplicable();
    }

    @Override
    public boolean isAllowCashDiscount() {
        return procurementSettings != null && procurementSettings.isAllowCashDiscount();
    }

    public String getCashDiscountPct() {
        return procurementSettings != null ? procurementSettings.getCashDiscountPct() : null;
    }

    public String getCashDiscountAllowedDays() {
        return procurementSettings != null ? procurementSettings.getCashDiscountAllowedDays() : null;
    }

    @Override
    public boolean isEnableBaleWiseQty() {
        return procurementSettings != null && procurementSettings.isEnableBaleWiseQty();
    }

    /**
     * Converts a single-row VendorRow representation into this modular structure.
     */
    public static MergedProcurementVendorData fromRow(VendorRow row) {
        if (row == null) return null;

        VendorHeaderInformation header = VendorHeaderInformation.builder()
                .testCaseId(row.getTestCaseId())
                .vendorId(row.getVendorId())
                .vendorName(row.getVendorName())
                .alias(row.getAlias())
                .build();

        VendorGeneralInformation general = VendorGeneralInformation.builder()
                .testCaseId(row.getTestCaseId())
                .companyType(row.getCompanyType() != null && !row.getCompanyType().isBlank() ? row.getCompanyType() : "Others")
                .industryType(row.getIndustryType() != null && !row.getIndustryType().isBlank() ? row.getIndustryType() : "Others")
                .className(row.getClassName())
                .arLedger(row.getArLedger())
                .contactPerson(row.getContactPerson())
                .mobileNo(row.getMobileNo())
                .address(row.getAddress())
                .city(row.getCity())
                .pincode(row.getPincode())
                .build();

        VendorProcurementSettings procurement = VendorProcurementSettings.builder()
                .testCaseId(row.getTestCaseId())
                .taxRegion(row.getTaxRegion())
                .tradeGroup(row.getTradeGroup())
                .purchaseTerm(row.getPurchaseTerm())
                .build();

        VendorFinanceSettings finance = VendorFinanceSettings.builder()
                .testCaseId(row.getTestCaseId())
                .panAvailable(row.getPanAvailable() != null ? row.getPanAvailable() : "Yes")
                .panNo(row.getPanNo())
                .gstCategory(row.getGstCategory() != null && !row.getGstCategory().isBlank() ? row.getGstCategory() : "Unregistered")
                .gstinNo(row.getGstinNo())
                .purchaseLedger(row.getPurchaseLedger())
                .tdsApplicable(row.getTdsApplicable() != null ? row.getTdsApplicable() : "No")
                .tdsSource(row.getTdsSource())
                .tdsSection(row.getTdsSection())
                .build();

        return MergedProcurementVendorData.builder()
                .headerInformation(header)
                .generalInformation(general)
                .procurementSettings(procurement)
                .salesSettings(VendorSalesSettings.builder().testCaseId(row.getTestCaseId()).build())
                .financeSettings(finance)
                .build();
    }
}
