package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.pages.enums.master.LedgerNatureOption;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.Faker.FakerUtils;
import com.gsl.utils.Faker.party.Completeness;
import com.gsl.utils.Faker.party.PartyDataFactory;
import com.gsl.utils.Faker.party.PartyProfile;

import java.util.List;

/**
 * Builds {@link MergedFinanceLedgerData} templates for Finance -> Ledger scenarios.
 */
public final class LedgerTemplateLoader {

    private LedgerTemplateLoader() {}

    public static MergedFinanceLedgerData positiveMandatoryOnly(LedgerLiveDbRefs refs) {
        String code = FakerUtils.randomPrefixedCode("GL", 3, 3);
        return MergedFinanceLedgerData.builder()
                .masterTestData(new MasterTestData("Ledger Mandatory Only", "Ledger Master", 0, "", "FIN_GL_MANDATORY", 1))
                .ledgerName("Test Ledger " + code)
                .abbreviation(code)
                .groupName(refs.getGroupName())
                .nature(LedgerNatureOption.GENERAL)
                .subLedgerApplicable(false)
                .siteApplicable(false)
                .build();
    }

    public static MergedFinanceLedgerData positiveAllFields(LedgerLiveDbRefs refs) {
        String code = FakerUtils.randomPrefixedCode("GL", 3, 3);
        PartyProfile profile = PartyDataFactory.generator().next(Completeness.FULL);
        return MergedFinanceLedgerData.builder()
                .masterTestData(new MasterTestData("Ledger All Fields", "Ledger Master", 0, "", "FIN_GL_ALL", 1))
                .ledgerName(profile.name() + " " + code)
                .abbreviation(code)
                .groupName(refs.getGroupName())
                .nature(LedgerNatureOption.GENERAL)
                .subLedgerApplicable(true)
                .siteApplicable(refs.getSiteName() != null)
                .chequeLabel(profile.name())
                .tdsSource(refs.getTdsSource())
                .cstNo(FakerUtils.randomPrefixedCode("CST", 3, 5))
                .lstNo(FakerUtils.randomPrefixedCode("LST", 3, 5))
                .panNo(profile.pan())
                .interestRate("12.5")
                .contactPerson(profile.contactPerson())
                .mobileNo(profile.mobile())
                .address(profile.address())
                .city(refs.getCity())
                .stdCode("033")
                .district(profile.district())
                .state(profile.state())
                .pincode(profile.pin())
                .country("India")
                .phoneNo1(profile.landline())
                .phoneNo2(profile.landline())
                .phoneNo3(profile.landline())
                .faxNo1(profile.landline())
                .faxNo2(profile.landline())
                .email(profile.email())
                .website(profile.website())
                .applicableSites(refs.getSiteName() != null ? List.of(refs.getSiteName()) : List.of())
                .build();
    }

    public static MergedFinanceLedgerData negBlankName(LedgerLiveDbRefs refs) {
        String code = FakerUtils.randomPrefixedCode("GL", 3, 3);
        return MergedFinanceLedgerData.builder()
                .masterTestData(new MasterTestData("Ledger Blank Name", "Ledger Master", 0, "", "FIN_GL_NEG_NAME", 1))
                .ledgerName("")
                .abbreviation(code)
                .groupName(refs.getGroupName())
                .build();
    }

    public static MergedFinanceLedgerData negBlankAbbreviation(LedgerLiveDbRefs refs) {
        String code = FakerUtils.randomPrefixedCode("GL", 3, 3);
        return MergedFinanceLedgerData.builder()
                .masterTestData(new MasterTestData("Ledger Blank Abbreviation", "Ledger Master", 0, "", "FIN_GL_NEG_ABBRE", 1))
                .ledgerName("Test Ledger " + code)
                .abbreviation("")
                .groupName(refs.getGroupName())
                .build();
    }

    public static MergedFinanceLedgerData boundMaxLenName(LedgerLiveDbRefs refs) {
        String code = FakerUtils.randomPrefixedCode("GL", 2, 3);
        return MergedFinanceLedgerData.builder()
                .masterTestData(new MasterTestData("Ledger Max Len Name", "Ledger Master", 0, "", "FIN_GL_BND_NAME", 1))
                .ledgerName(("L_" + "A".repeat(45) + "_" + code))
                .abbreviation(code)
                .groupName(refs.getGroupName())
                .nature(LedgerNatureOption.GENERAL)
                .build();
    }
}
