package com.gsl.testdata.Procurement.Setup.Vendor;

import com.gsl.testdata.annotations.Mandatory;
import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Test-data model for Vendor Master "Finance" tab.
 * Covers Statutory (PAN, GSTIN, CIN), Bank Details, Ledgers (Purchase, Return), and TDS configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Sheet(name = "Finance")
public class VendorFinanceSettings {

    @Mandatory
    @Column(name = "TestCaseID")
    private String testCaseId;

    // Statutory
    @Column(name = "PAN Available")
    @Builder.Default
    private String panAvailable = "Yes";

    @Column(name = "PAN No")
    private String panNo;

    @Column(name = "CIN No")
    private String cinNo;

    @Mandatory
    @Column(name = "GST Category")
    @Builder.Default
    private String gstCategory = "Unregistered";

    @Column(name = "GSTIN")
    private String gstinNo;

    private String gstinDate;

    @Column(name = "GST State")
    private String gstState;

    @Column(name = "Taxpayer type")
    private String taxpayerType;

    @Column(name = "GSTIN Status")
    private String gstinStatus;

    @Column(name = "Verified On")
    private String gstinVerifiedOn;

    @Column(name = "Transporter ID")
    private String transporterId;

    @Column(name = "VAT No")
    private String vatNo;

    private String vatDate;

    @Column(name = "CST No")
    private String cstNo;

    private String cstDate;

    @Column(name = "Excise No")
    private String exciseNo;

    private String exciseDate;

    @Column(name = "Service Tax No")
    private String serviceTaxNo;

    private String serviceTaxDate;

    @Column(name = "Service Tax Category")
    private String serviceTaxCategory;

    @Column(name = "SSI No")
    private String ssiNo;

    private String microSmallEstdNo;

    // Bank Details
    @Column(name = "Bank Name")
    private String bankName;

    @Column(name = "Account No")
    private String bankAccountNo;

    @Column(name = "IFSC Code")
    private String bankIfscCode;

    @Column(name = "MICR Code")
    private String bankMicrCode;

    @Column(name = "RTGS Code")
    private String bankRtgsCode;

    @Column(name = "Cheque Label")
    private String bankChequeLabel;

    // Ledgers
    @Mandatory
    @Column(name = "Purchase Ledger")
    private String purchaseLedger;

    @Column(name = "Purchase Return Ledger")
    private String purchaseReturnLedger;

    // TDS
    @Column(name = "TDS Applicable")
    @Builder.Default
    private String tdsApplicable = "No";

    @Column(name = "Specify TDS Source")
    private String tdsSource;

    @Column(name = "TDS Section")
    private String tdsSection;

    @Builder.Default
    private java.util.List<com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry> transactLedgers = java.util.Collections.emptyList();

    @Builder.Default
    private java.util.List<com.gsl.pages.pagecomponent.Common.subledger.finance.TdsRowEntry> tdsRows = java.util.Collections.emptyList();

    public boolean isPanAvailableBool() {
        return panAvailable == null || !"no".equalsIgnoreCase(panAvailable.trim());
    }

    public boolean isTdsApplicableBool() {
        return tdsApplicable != null && ("yes".equalsIgnoreCase(tdsApplicable.trim()) || "y".equalsIgnoreCase(tdsApplicable.trim()));
    }
}
