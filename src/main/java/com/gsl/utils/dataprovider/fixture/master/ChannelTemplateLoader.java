package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSalesChannelData;

/**
 * Builds {@link MergedSalesChannelData} templates for Channel Master scenarios
 * using live reference values from {@link SubLedgerLiveDbRefs}.
 */
public final class ChannelTemplateLoader {

    private ChannelTemplateLoader() {
    }

    // ─── Positive Templates ───────────────────────────────────────────────────

    public static MergedSalesChannelData positiveMandatoryOnly(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        return baseBuilder(refs, slid, "Channel Mandatory Only", "SLS_CHAN_MANDATORY")
                .build();
    }

    public static MergedSalesChannelData positiveAllFields(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        var profile = com.gsl.utils.Faker.party.PartyDataFactory.generator().next(com.gsl.utils.Faker.party.Completeness.FULL);
        refs.addLog("[Faker] Region=" + com.gsl.utils.Faker.FakerContext.current().region() + ", Profile=" + profile.name());
        return baseBuilder(refs, slid, profile.name(), "SLS_CHAN_ALL")
                .isMarketplace(true)
                .transporterName(refs.getTransporterName())
                .marketplaceChannelCode(com.gsl.utils.Faker.FakerUtils.randomPrefixedCode("MKT", 2, 2))
                .remarks(com.gsl.utils.Faker.FakerUtils.randomRemarks())
                .recalculateTax(false)
                .allowAutoGstDocNumber(false)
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
                .panAvailable(true)
                .panNo(profile.pan())
                .gstCategory(refs.getGstCategory())
                .gstinNo(refs.getGstinNo())
                .bankName(profile.bankName())
                .bankAccountNo(profile.bankAccount())
                .bankIfscCode(profile.ifsc())
                .bankMicrCode(com.gsl.utils.Faker.FakerUtils.randomPrefixedCode("", 0, 9))
                .bankRtgsCode(profile.ifsc())
                .bankChequeLabel(profile.name())
                .transactLedgers(java.util.List.of(
                        new com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry(
                                refs.getPurchaseGlName(), false, java.util.List.of())))
                .build();
    }

    public static MergedSalesChannelData positiveMarketplace(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        return baseBuilder(refs, slid, "Amazon India Channel", "SLS_CHAN_MKT")
                .isMarketplace(true)
                .marketplaceChannelCode("AMZN_IN")
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .gstCategory(refs.getGstCategory())
                .gstinNo(refs.getGstinNo())
                .build();
    }

    public static MergedSalesChannelData positiveGstRegistered(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        return baseBuilder(refs, slid, "Channel GST Registered", "SLS_CHAN_GST_REG")
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .gstCategory("Registered Regular")
                .gstinNo(refs.getGstinNo())
                .build();
    }

    public static MergedSalesChannelData positiveShippingCopyBilling(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        return baseBuilder(refs, slid, "Channel Shipping Copy Billing", "SLS_CHAN_SHIP_COPY")
                .build();
    }

    // ─── Negative Templates ───────────────────────────────────────────────────

    public static MergedSalesChannelData negBlankId(SubLedgerLiveDbRefs refs) {
        MergedSalesChannelData d = baseBuilder(refs, "", "Channel Blank ID", "SLS_CHAN_NEG_ID").build();
        d.getMasterTestData().setTestcasename("Validation error: Channel ID is required");
        return d;
    }

    public static MergedSalesChannelData negBlankName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        MergedSalesChannelData d = baseBuilder(refs, slid, "", "SLS_CHAN_NEG_NAME").build();
        d.setChannelName("");
        d.getMasterTestData().setTestcasename("Validation error: Name is required");
        return d;
    }

    public static MergedSalesChannelData negBlankClass(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        MergedSalesChannelData d = baseBuilder(refs, slid, "Channel Blank Class", "SLS_CHAN_NEG_CLS").build();
        d.setClassName("");
        d.getMasterTestData().setTestcasename("Validation error: Class Name is required");
        return d;
    }

    public static MergedSalesChannelData negDuplicateId(SubLedgerLiveDbRefs refs) {
        MergedSalesChannelData d = baseBuilder(refs, "CHAN_DUPLICATE_TEST", "Channel Duplicate", "SLS_CHAN_NEG_DUP")
                .build();
        d.getMasterTestData().setTestcasename("Validation error: Duplicate Channel ID");
        return d;
    }

    // ─── Boundary Templates ───────────────────────────────────────────────────

    public static MergedSalesChannelData boundMaxLenName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CHANNEL);
        String maxName = "A".repeat(100);
        return baseBuilder(refs, slid, maxName, "SLS_CHAN_BND_NAME").build();
    }

    public static MergedSalesChannelData boundMaxLenId(SubLedgerLiveDbRefs refs) {
        String maxId = "CH_" + "9".repeat(22); // 25 chars total
        return baseBuilder(refs, maxId, "Channel Max Len ID", "SLS_CHAN_BND_ID").build();
    }

    private static MergedSalesChannelData.MergedSalesChannelDataBuilder baseBuilder(
            SubLedgerLiveDbRefs refs, String slid, String name, String tcId) {

        return MergedSalesChannelData.builder()
                .masterTestData(new MasterTestData("Scenario template for " + name, "Channel Master", 0, "", tcId, 1))
                .channelId(slid)
                .channelName(name)
                .alias(SubLedgerIdGenerator.generateAlias(slid))
                .isMarketplace(true)
                .className(refs.getClassName())
                .arLedger(refs.getArApLedgerName())
                .contactPerson("Sanjay Verma")
                .mobileNo("9830087654")
                .address(refs.getAddress())
                .city(refs.getCity())
                .pincode(refs.getPincode())
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .gstCategory(refs.getGstCategory())
                .gstinNo(refs.getGstinNo())
                .tdsApplicable(false);
    }
}
