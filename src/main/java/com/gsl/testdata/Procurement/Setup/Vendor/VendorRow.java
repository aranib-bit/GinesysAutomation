package com.gsl.testdata.Procurement.Setup.Vendor;

import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Excel row mapping for Vendor Master creation in Procurement -> Setup -> Vendor.
 * Mapped to the "Vendor" sheet in Vendor.xlsx via ZeroCell.
 */
@Getter
@Setter
@ToString
@Sheet(name = "Vendor")
public class VendorRow {

    @Column(name = "TestCaseID")
    private String testCaseId;

    @Column(name = "TestSuite")
    private String testSuite;

    @Column(name = "VendorID")
    private String vendorId;

    @Column(name = "VendorName")
    private String vendorName;

    @Column(name = "Alias")
    private String alias;

    @Column(name = "CompanyType")
    private String companyType;

    @Column(name = "IndustryType")
    private String industryType;

    @Column(name = "ClassName")
    private String className;

    @Column(name = "ARLedger")
    private String arLedger;

    @Column(name = "ContactPerson")
    private String contactPerson;

    @Column(name = "MobileNo")
    private String mobileNo;

    @Column(name = "Address")
    private String address;

    @Column(name = "City")
    private String city;

    @Column(name = "Pincode")
    private String pincode;

    @Column(name = "TaxRegion")
    private String taxRegion;

    @Column(name = "TradeGroup")
    private String tradeGroup;

    @Column(name = "PurchaseTerm")
    private String purchaseTerm;

    @Column(name = "PurchaseLedger")
    private String purchaseLedger;

    @Column(name = "PanAvailable")
    private String panAvailable;

    @Column(name = "PanNo")
    private String panNo;

    @Column(name = "GstCategory")
    private String gstCategory;

    @Column(name = "GstinNo")
    private String gstinNo;

    @Column(name = "TdsApplicable")
    private String tdsApplicable;

    @Column(name = "TdsSource")
    private String tdsSource;

    @Column(name = "TdsSection")
    private String tdsSection;
}
