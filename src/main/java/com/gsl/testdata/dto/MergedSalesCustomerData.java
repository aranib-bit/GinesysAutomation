package com.gsl.testdata.dto;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.Procurement.Setup.Vendor.VendorSalesSettings;
import com.gsl.testdata.StampableInvocationData;
import com.gsl.utils.dataprovider.fixture.master.CustomerScenarioType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Merged Sales Customer test data DTO, implementing {@link SubLedgerData} and {@link StampableInvocationData}.
 * Parallels {@link MergedProcurementVendorData}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MergedSalesCustomerData implements StampableInvocationData, SubLedgerData {

    private MasterTestData masterTestData;

    // ─── Header Information ───────────────────────────────────────────────────
    private String customerId;
    private String customerName;
    private String alias;

    // ─── General Information ──────────────────────────────────────────────────
    @Builder.Default
    private String companyType = "Others";
    @Builder.Default
    private String industryType = "Others";
    private String productType;
    private String brandName;
    private String directorOwnerName;
    private String className;
    private String arLedger;
    private String transporterName;
    @Builder.Default
    private String modeOfOperations = "Outright Sale";
    private String remarks;
    private String contactPerson;
    private String mobileNo;
    private String address;
    private String city;
    private String district;
    private String pincode;
    private String officeNo1;
    private String officeNo2;
    private String officeNo3;
    private String residenceNo;
    private String faxNo;
    private String email;
    private String alternativeEmail;
    private String website;

    // ─── Sales Settings ───────────────────────────────────────────────────────
    private String taxRegion;
    private String tradeGroup;
    private String salesTerm;
    private String salesForm;
    private String priceListName;
    private VendorSalesSettings salesSettings;

    // ─── Finance Settings ─────────────────────────────────────────────────────
    @Builder.Default
    private boolean panAvailable = true;
    private String panNo;
    private String cinNo;
    @Builder.Default
    private String gstCategory = "Registered Regular";
    private String gstinNo;
    private String gstState;
    private String bankName;
    private String bankAccountNo;
    private String bankIfscCode;
    private String bankMicrCode;
    private String bankRtgsCode;
    private String bankChequeLabel;
    private String salesLedger;
    private String salesReturnLedger;
    @Builder.Default
    private List<com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry> transactLedgers = new ArrayList<>();
    @Builder.Default
    private boolean tdsApplicable = false;
    private String tdsSource;
    @Builder.Default
    private List<com.gsl.pages.pagecomponent.Common.subledger.finance.TdsRowEntry> tdsRows = new ArrayList<>();

    // ─── Invocation metadata (StampableInvocationData) ─────────────────────────
    private int invocationIndex;
    private int totalInvocations;

    // ─── Scenario metadata ────────────────────────────────────────────────────
    private CustomerScenarioType scenarioType;

    // ─── DB / Diagnostics metadata ───────────────────────────────────────────
    @Builder.Default
    private List<String> dbGatheringLog = new ArrayList<>();

    @Override
    public SubLedgerDomain getDomain() {
        return SubLedgerDomain.CUSTOMER;
    }

    @Override
    public String getSubLedgerId() {
        return customerId;
    }

    @Override
    public String getSubLedgerName() {
        return customerName;
    }

    @Override
    public String getArApLedger() {
        return arLedger;
    }

    @Override
    public boolean isTdsApplicable() {
        return tdsApplicable;
    }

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
}
