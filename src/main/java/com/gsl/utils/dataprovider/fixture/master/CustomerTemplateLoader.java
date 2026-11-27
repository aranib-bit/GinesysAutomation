package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSalesCustomerData;

/**
 * Builds {@link MergedSalesCustomerData} templates for Customer Master scenarios
 * using live reference values from {@link SubLedgerLiveDbRefs}.
 */
public final class CustomerTemplateLoader {

    private CustomerTemplateLoader() {}

    // ─── Positive Templates ───────────────────────────────────────────────────

    public static MergedSalesCustomerData positiveMandatoryOnly(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        return baseBuilder(refs, slid, "Customer Mandatory Only", "SLS_CUST_MANDATORY")
                .build();
    }

    public static MergedSalesCustomerData positiveAllFields(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        var profile = com.gsl.utils.Faker.party.PartyDataFactory.generator().next(com.gsl.utils.Faker.party.Completeness.FULL);
        refs.addLog("[Faker] Region=" + com.gsl.utils.Faker.FakerContext.current().region() + ", Profile=" + profile.name());
        return baseBuilder(refs, slid, profile.name(), "SLS_CUST_ALL")
                .productType("Apparel")
                .brandName(profile.abbreviation())
                .directorOwnerName(profile.contactPerson())
                .transporterName(refs.getTransporterName())
                .modeOfOperations("Outright Sale")
                .remarks(com.gsl.utils.Faker.FakerUtils.randomRemarks())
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
                .taxRegion(refs.getTaxRegion())
                .tradeGroup(refs.getTradeGroup())
                .salesTerm(refs.getSalesTerm())
                .priceListName(refs.getPriceListName())
                .salesSettings(com.gsl.testdata.Procurement.Setup.Vendor.VendorSalesSettings.builder()
                        .agentName(refs.getAgentName())
                        .commissionPct("2.5")
                        .creditRating(refs.getCreditRating())
                        .invoiceDueDateDays("30")
                        .interestChargedPct("1.5")
                        .creditRuleViolation(com.gsl.pages.enums.master.CreditRuleViolationOption.CREDIT_LIMIT_AND_OVERDUE)
                        .creditLimit(new java.math.BigDecimal("100000"))
                        .tolerancePct("5")
                        .creditDays(30)
                        .overdueAmount("25000")
                        .logisticsApplicable(true)
                        .build())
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
                .salesLedger(refs.getSalesLedgerName())
                .transactLedgers(java.util.List.of(
                        new com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry(
                                refs.getPurchaseGlName(), false, java.util.List.of())))
                .build();
    }

    public static MergedSalesCustomerData positiveFullSales(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        return baseBuilder(refs, slid, "Customer Full Sales", "SLS_CUST_FULL")
                .taxRegion(refs.getTaxRegion())
                .tradeGroup(refs.getTradeGroup())
                .salesTerm(refs.getPurchaseTerm())
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .gstCategory(refs.getGstCategory())
                .gstinNo(refs.getGstinNo())
                .salesLedger(refs.getArApLedgerName())
                .build();
    }

    public static MergedSalesCustomerData positiveGstRegistered(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        return baseBuilder(refs, slid, "Customer GST Registered", "SLS_CUST_GST_REG")
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .gstCategory("Registered Regular")
                .gstinNo(refs.getGstinNo())
                .build();
    }

    public static MergedSalesCustomerData positiveGstUnregistered(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        return baseBuilder(refs, slid, "Customer GST Unregistered", "SLS_CUST_GST_UNREG")
                .panAvailable(false)
                .gstCategory("Unregistered")
                .build();
    }

    public static MergedSalesCustomerData positiveShippingCopyBilling(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        return baseBuilder(refs, slid, "Customer Shipping Copy Billing", "SLS_CUST_SHIP_COPY")
                .build();
    }

    // ─── Negative Templates ───────────────────────────────────────────────────

    public static MergedSalesCustomerData negBlankId(SubLedgerLiveDbRefs refs) {
        MergedSalesCustomerData d = baseBuilder(refs, "", "Customer Blank ID", "SLS_CUST_NEG_ID").build();
        d.getMasterTestData().setTestcasename("Validation error: Customer ID is required");
        return d;
    }

    public static MergedSalesCustomerData negBlankName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        MergedSalesCustomerData d = baseBuilder(refs, slid, "", "SLS_CUST_NEG_NAME").build();
        d.setCustomerName("");
        d.getMasterTestData().setTestcasename("Validation error: Customer Name is required");
        return d;
    }

    public static MergedSalesCustomerData negBlankClass(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        MergedSalesCustomerData d = baseBuilder(refs, slid, "Customer Blank Class", "SLS_CUST_NEG_CLS").build();
        d.setClassName("");
        d.getMasterTestData().setTestcasename("Validation error: Class Name is required");
        return d;
    }

    public static MergedSalesCustomerData negBlankArApLedger(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        MergedSalesCustomerData d = baseBuilder(refs, slid, "Customer Blank AR Ledger", "SLS_CUST_NEG_GL").build();
        d.setArLedger("");
        d.getMasterTestData().setTestcasename("Validation error: AR Ledger is required");
        return d;
    }

    public static MergedSalesCustomerData negDuplicateId(SubLedgerLiveDbRefs refs) {
        MergedSalesCustomerData d = baseBuilder(refs, "CUST_DUPLICATE_TEST", "Customer Duplicate", "SLS_CUST_NEG_DUP").build();
        d.getMasterTestData().setTestcasename("Validation error: Duplicate Customer ID");
        return d;
    }

    public static MergedSalesCustomerData negInvalidPan(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        MergedSalesCustomerData d = baseBuilder(refs, slid, "Customer Invalid PAN", "SLS_CUST_NEG_PAN")
                .panAvailable(true)
                .panNo("INVALID_PAN")
                .build();
        d.getMasterTestData().setTestcasename("Validation error: Invalid PAN format");
        return d;
    }

    public static MergedSalesCustomerData negInvalidGstin(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        MergedSalesCustomerData d = baseBuilder(refs, slid, "Customer Invalid GSTIN", "SLS_CUST_NEG_GSTIN")
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .gstCategory("Registered Regular")
                .gstinNo("INVALID_GSTIN")
                .build();
        d.getMasterTestData().setTestcasename("Validation error: Invalid GSTIN");
        return d;
    }

    // ─── Boundary Templates ───────────────────────────────────────────────────

    public static MergedSalesCustomerData boundMaxLenName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.CUSTOMER);
        String maxName = "A".repeat(100);
        return baseBuilder(refs, slid, maxName, "SLS_CUST_BND_NAME").build();
    }

    public static MergedSalesCustomerData boundMaxLenId(SubLedgerLiveDbRefs refs) {
        String maxId = "CU_" + "9".repeat(22); // 25 chars total
        return baseBuilder(refs, maxId, "Customer Max Len ID", "SLS_CUST_BND_ID").build();
    }

    private static MergedSalesCustomerData.MergedSalesCustomerDataBuilder baseBuilder(
            SubLedgerLiveDbRefs refs, String slid, String name, String tcId) {

        return MergedSalesCustomerData.builder()
                .masterTestData(new MasterTestData("Scenario template for " + name, "Customer Master", 0, "", tcId, 1))
                .customerId(slid)
                .customerName(name)
                .alias(SubLedgerIdGenerator.generateAlias(slid))
                .companyType("Others")
                .industryType("Others")
                .className(refs.getClassName())
                .arLedger(refs.getArApLedgerName())
                .contactPerson("Ananya Sen")
                .mobileNo("9830098765")
                .address(refs.getAddress())
                .city(refs.getCity())
                .pincode(refs.getPincode())
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .gstCategory(refs.getGstCategory())
                .gstinNo(refs.getGstinNo())
                .salesLedger(refs.getArApLedgerName())
                .tdsApplicable(false);
    }
}
