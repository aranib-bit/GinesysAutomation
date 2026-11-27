package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSubLedgerOtherData;

/**
 * Builds {@link MergedSubLedgerOtherData} templates for Sub Ledger - Others scenarios
 * using live reference values from {@link SubLedgerLiveDbRefs}.
 */
public final class SubLedgerOtherTemplateLoader {

    private SubLedgerOtherTemplateLoader() {}

    // ─── Positive Templates ───────────────────────────────────────────────────

    public static MergedSubLedgerOtherData positiveMandatoryOnly(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        return baseBuilder(refs, slid, "Sub Ledger Other Mandatory", "FIN_SLO_MANDATORY")
                .build();
    }

    public static MergedSubLedgerOtherData positiveAllFields(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        var profile = com.gsl.utils.Faker.party.PartyDataFactory.generator().next(com.gsl.utils.Faker.party.Completeness.FULL);
        refs.addLog("[Faker] Region=" + com.gsl.utils.Faker.FakerContext.current().region() + ", Profile=" + profile.name());
        return baseBuilder(refs, slid, profile.name(), "FIN_SLO_ALL")
                .arLedger(null)
                .chequeLabel(profile.name())
                .panAvailable(true)
                .panNo(profile.pan())
                .transporterName(refs.getTransporterName())
                .marketplaceChannelCode("O" + (System.nanoTime() % 1000000))
                .remarks(com.gsl.utils.Faker.FakerUtils.randomRemarks())
                .gstCategory("Unregistered")
                .contactPerson(profile.contactPerson())
                .mobileNo(profile.mobile())
                .officeNo1(profile.landline())
                .officeNo2(profile.landline())
                .officeNo3(profile.landline())
                .residenceNo(profile.landline())
                .faxNo(profile.landline())
                .address(profile.address())
                .city(refs.getCity())
                .district(profile.district())
                .pincode(profile.pin())
                .email(profile.email())
                .alternativeEmail(com.gsl.utils.Faker.FakerUtils.randomEmail())
                .website(profile.website())
                .shippingSameAsBilling(true)
                .transactLedgers(java.util.List.of(
                        new com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry(
                                refs.getPurchaseGlName(), false, java.util.List.of())))
                .build();
    }

    public static MergedSubLedgerOtherData positiveWithGst(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        return baseBuilder(refs, slid, "Sub Ledger Other GST", "FIN_SLO_GST")
                .gstCategory("Registered Regular")
                .gstinNo(refs.getGstinNo())
                .gstState(refs.getState())
                .build();
    }

    public static MergedSubLedgerOtherData positiveWithPan(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        return baseBuilder(refs, slid, "Sub Ledger Other PAN", "FIN_SLO_PAN")
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .build();
    }

    public static MergedSubLedgerOtherData positiveShippingCopyBilling(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        return baseBuilder(refs, slid, "Sub Ledger Other Shipping", "FIN_SLO_SHIP")
                .build();
    }

    // ─── Negative Templates ───────────────────────────────────────────────────

    public static MergedSubLedgerOtherData negBlankId(SubLedgerLiveDbRefs refs) {
        MergedSubLedgerOtherData d = baseBuilder(refs, "", "Sub Ledger Other Blank ID", "FIN_SLO_NEG_ID").build();
        d.getMasterTestData().setTestcasename("Validation error: Sub Ledger ID is required");
        return d;
    }

    public static MergedSubLedgerOtherData negBlankName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        MergedSubLedgerOtherData d = baseBuilder(refs, slid, "", "FIN_SLO_NEG_NAME").build();
        d.setSubLedgerName("");
        d.getMasterTestData().setTestcasename("Validation error: Name is required");
        return d;
    }

    public static MergedSubLedgerOtherData negBlankClass(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        MergedSubLedgerOtherData d = baseBuilder(refs, slid, "Sub Ledger Other Blank Class", "FIN_SLO_NEG_CLS").build();
        d.setClassName("");
        d.getMasterTestData().setTestcasename("Validation error: Class Name is required");
        return d;
    }

    public static MergedSubLedgerOtherData negDuplicateId(SubLedgerLiveDbRefs refs) {
        MergedSubLedgerOtherData d = baseBuilder(refs, "SLO_DUPLICATE_TEST", "Sub Ledger Other Duplicate", "FIN_SLO_NEG_DUP").build();
        d.getMasterTestData().setTestcasename("Validation error: Duplicate Sub Ledger ID");
        return d;
    }

    // ─── Boundary Templates ───────────────────────────────────────────────────

    public static MergedSubLedgerOtherData boundMaxLenName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_OTHER);
        String maxName = "A".repeat(100);
        return baseBuilder(refs, slid, maxName, "FIN_SLO_BND_NAME").build();
    }

    public static MergedSubLedgerOtherData boundMaxLenId(SubLedgerLiveDbRefs refs) {
        String maxId = "SO_" + "9".repeat(22); // 25 chars total
        return baseBuilder(refs, maxId, "Sub Ledger Other Max Len ID", "FIN_SLO_BND_ID").build();
    }

    private static MergedSubLedgerOtherData.MergedSubLedgerOtherDataBuilder baseBuilder(
            SubLedgerLiveDbRefs refs, String slid, String name, String tcId) {

        return MergedSubLedgerOtherData.builder()
                .masterTestData(new MasterTestData("Scenario template for " + name, "Sub Ledger - Other Master", 0, "", tcId, 1))
                .subLedgerId(slid)
                .subLedgerName(name)
                .alias("")
                .className(refs.getClassName())
                .arLedger(refs.getArApLedgerName())
                .chequeLabel(name)
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .contactPerson("Debabrata Roy")
                .mobileNo("9830054321")
                .address(refs.getAddress())
                .city(refs.getCity())
                .pincode(refs.getPincode())
                .gstCategory("Unregistered")
                .tdsApplicable(false);
    }
}
