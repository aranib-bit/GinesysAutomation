package com.gsl.testdata.Procurement.Setup.Vendor;

import com.gsl.testdata.annotations.Mandatory;
import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Test-data model for Vendor Master "General" tab.
 * Covers Information (Company/Industry Type, Product, Brand, Owner),
 * General (Class Name, A/R Ledger, Transporter, Remarks),
 * Billing Details (Contact Person, Mobile, Office No 1, Address, City, District, Pincode, Email, Website),
 * and Shipping Details (Same as Billing).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Sheet(name = "General")
public class VendorGeneralInformation {

    @Mandatory
    @Column(name = "TestCaseID")
    private String testCaseId;

    @Column(name = "Company Type")
    @Builder.Default
    private String companyType = "Others";

    @Column(name = "Industry Type")
    @Builder.Default
    private String industryType = "Others";

    @Column(name = "Product Type")
    private String productType;

    @Column(name = "Brand Name")
    private String brandName;

    @Column(name = "Director / Owner Name")
    private String directorOwnerName;

    @Mandatory
    @Column(name = "Class Name")
    private String className;

    @Mandatory
    @Column(name = "A/R Ledger")
    private String arLedger;

    @Column(name = "Transporter Name")
    private String transporterName;

    @Column(name = "Remarks")
    private String remarks;

    @Column(name = "Contact Person")
    private String contactPerson;

    @Column(name = "Mobile No")
    private String mobileNo;

    @Column(name = "Office No. 1")
    private String officeNo1;

    @Column(name = "Office No. 2")
    private String officeNo2;

    @Column(name = "Office No. 3")
    private String officeNo3;

    @Column(name = "Residence No.")
    private String residenceNo;

    @Column(name = "Fax No.")
    private String faxNo;

    @Column(name = "Address")
    private String address;

    @Column(name = "City")
    private String city;

    @Column(name = "District")
    private String district;

    @Column(name = "Pincode")
    private String pincode;

    @Column(name = "Email")
    private String email;

    @Column(name = "Alternative email id")
    private String alternativeEmail;

    @Column(name = "Website")
    private String website;

    @Column(name = "Shipping Same as Billing")
    @Builder.Default
    private boolean shippingSameAsBilling = true;
}
