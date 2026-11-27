package com.gsl.testdata.Procurement.Setup.Vendor;

import com.gsl.testdata.annotations.Mandatory;
import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Test-data model for Vendor Master "Procurement" tab.
 * Covers Document Settings, Item Settings, Price Settings, Order Settings, and Incoming Logistics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Sheet(name = "Procurement")
public class VendorProcurementSettings {

    @Mandatory
    @Column(name = "TestCaseID")
    private String testCaseId;

    @Mandatory
    @Column(name = "Tax Region")
    private String taxRegion;

    @Mandatory
    @Column(name = "Trade Group")
    private String tradeGroup;

    @Mandatory
    @Column(name = "Purchase Term")
    private String purchaseTerm;

    @Column(name = "Price List Name")
    private String priceListName;

    @Column(name = "Purchase Form")
    @Builder.Default
    private String purchaseForm = "None";

    @Column(name = "Due Date Basis")
    @Builder.Default
    private String dueDateBasis = "Entry Date";

    @Column(name = "Allow Consignment Purchase")
    @Builder.Default
    private boolean allowConsignment = false;

    @Column(name = "Allow Cash Discount")
    @Builder.Default
    private boolean allowCashDiscount = false;

    // Conditional children of "Allow Cash Discount" (mandatory when the flag is on)
    // Optional Excel columns "Cash Discount Percentage" / "Cash Discount Allowed Days" (Procurement sheet): NOT @Column
    // mapped because XlsxReader hard-fails when a header is absent from existing workbooks; merged by
    // ExcelVendorDataSource via OptionalColumnMerger. Defaults apply when the column/cell is absent.
    @Builder.Default
    private String cashDiscountPct = "2";

    @Builder.Default
    private String cashDiscountAllowedDays = "10";

    // Item Settings
    @Column(name = "RSP Markup %")
    @Builder.Default
    private String rspMarkupPct = "10";

    @Column(name = "RSP Round Off")
    @Builder.Default
    private String rspRoundOff = "Upper Round Off";

    @Column(name = "RSP Multiples of")
    @Builder.Default
    private String rspMultiplesOf = "5";

    @Column(name = "WSP Markup %")
    @Builder.Default
    private String wspMarkupPct = "8";

    @Column(name = "WSP Round Off")
    @Builder.Default
    private String wspRoundOff = "Upper Round Off";

    @Column(name = "WSP Multiples of")
    @Builder.Default
    private String wspMultiplesOf = "5";

    // Price Settings
    @Column(name = "Populate Item Basic Price")
    @Builder.Default
    private String basicPriceOption = "As per below definition";

    @Column(name = "Apply %")
    @Builder.Default
    private String applyPct = "5";

    @Column(name = "Markdown on Item")
    @Builder.Default
    private String markdownOnItem = "RSP (Retail Sale Price)";

    @Column(name = "Price Round Off")
    @Builder.Default
    private String priceRoundOff = "Upper Value";

    @Column(name = "Price Multiples of")
    @Builder.Default
    private String priceMultiplesOf = "1";

    // Order Settings
    @Column(name = "PO Booking Currency")
    private String poCurrency;

    @Column(name = "Deliver Within Days")
    @Builder.Default
    private String deliverWithinDays = "7";

    @Column(name = "Buffer Time Days")
    @Builder.Default
    private String bufferTimeDays = "2";

    @Column(name = "PO Limit Amount")
    @Builder.Default
    private String poLimitAmount = "50000";

    // Incoming Logistics
    @Column(name = "Logistics Applicable")
    @Builder.Default
    private boolean logisticsApplicable = false;

    @Column(name = "Gate Entry Applicable")
    @Builder.Default
    private boolean gateEntryApplicable = false;

    @Column(name = "Enable Bale wise Quantity")
    @Builder.Default
    private boolean enableBaleWiseQty = false;
}
