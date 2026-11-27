package com.gsl.testdata.Finance.Setup.Ledger;

import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.Data;

/**
 * Excel row POJO for the {@code Ledger} sheet of {@code Finance/Setup/Ledger.xlsx}.
 */
@Data
@Sheet(name = "Ledger")
public class LedgerRow {

    @Column(name = "TestCaseID")
    private String testCaseId;

    @Column(name = "TestCaseName")
    private String testCaseName;

    @Column(name = "ScenarioType")
    private String scenarioType;

    @Column(name = "LedgerName")
    private String ledgerName;

    @Column(name = "Abbreviation")
    private String abbreviation;

    @Column(name = "GroupName")
    private String groupName;

    @Column(name = "Nature")
    private String nature;

    @Column(name = "SubLedgerApplicable")
    private String subLedgerApplicable;

    @Column(name = "SiteApplicable")
    private String siteApplicable;

    @Column(name = "ChequeLabel")
    private String chequeLabel;

    @Column(name = "TdsSource")
    private String tdsSource;

    @Column(name = "CstNo")
    private String cstNo;

    @Column(name = "LstNo")
    private String lstNo;

    @Column(name = "PanNo")
    private String panNo;

    @Column(name = "InterestRate")
    private String interestRate;

    @Column(name = "ContactPerson")
    private String contactPerson;

    @Column(name = "MobileNo")
    private String mobileNo;

    @Column(name = "Address")
    private String address;

    @Column(name = "City")
    private String city;

    @Column(name = "StdCode")
    private String stdCode;

    @Column(name = "District")
    private String district;

    @Column(name = "State")
    private String state;

    @Column(name = "Pincode")
    private String pincode;

    @Column(name = "Country")
    private String country;

    @Column(name = "PhoneNo1")
    private String phoneNo1;

    @Column(name = "PhoneNo2")
    private String phoneNo2;

    @Column(name = "PhoneNo3")
    private String phoneNo3;

    @Column(name = "FaxNo1")
    private String faxNo1;

    @Column(name = "FaxNo2")
    private String faxNo2;

    @Column(name = "Email")
    private String email;

    @Column(name = "Website")
    private String website;

    @Column(name = "ApplicableSites")
    private String applicableSites;
}
