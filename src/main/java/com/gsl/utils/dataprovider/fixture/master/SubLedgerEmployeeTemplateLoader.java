package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedSubLedgerEmployeeData;

/**
 * Builds {@link MergedSubLedgerEmployeeData} templates for Sub Ledger - Employees scenarios
 * using live reference values from {@link SubLedgerLiveDbRefs}.
 */
public final class SubLedgerEmployeeTemplateLoader {

    private SubLedgerEmployeeTemplateLoader() {}

    // ─── Positive Templates ───────────────────────────────────────────────────

    public static MergedSubLedgerEmployeeData positiveMandatoryOnly(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        return baseBuilder(refs, slid, "Sub Ledger Employee Mandatory", "FIN_SLE_MANDATORY")
                .build();
    }

    public static MergedSubLedgerEmployeeData positiveAllFields(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        var profile = com.gsl.utils.Faker.party.PartyDataFactory.generator().next(com.gsl.utils.Faker.party.Completeness.FULL);
        refs.addLog("[Faker] Region=" + com.gsl.utils.Faker.FakerContext.current().region() + ", Profile=" + profile.name());
        return baseBuilder(refs, slid, profile.contactPerson(), "FIN_SLE_ALL")
                .chequeLabel(profile.contactPerson())
                .panAvailable(true)
                .panNo(profile.pan())
                .transporterName(refs.getTransporterName())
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

    public static MergedSubLedgerEmployeeData positiveWithGst(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        return baseBuilder(refs, slid, "Sub Ledger Employee GST", "FIN_SLE_GST")
                .gstCategory("Registered Regular")
                .gstinNo(refs.getGstinNo())
                .gstState(refs.getState())
                .build();
    }

    public static MergedSubLedgerEmployeeData positiveWithPan(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        return baseBuilder(refs, slid, "Sub Ledger Employee PAN", "FIN_SLE_PAN")
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .build();
    }

    public static MergedSubLedgerEmployeeData positiveShippingCopyBilling(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        return baseBuilder(refs, slid, "Sub Ledger Employee Shipping", "FIN_SLE_SHIP")
                .build();
    }

    // ─── Negative Templates ───────────────────────────────────────────────────

    public static MergedSubLedgerEmployeeData negBlankId(SubLedgerLiveDbRefs refs) {
        MergedSubLedgerEmployeeData d = baseBuilder(refs, "", "Sub Ledger Employee Blank ID", "FIN_SLE_NEG_ID").build();
        d.getMasterTestData().setTestcasename("Validation error: Employee ID is required");
        return d;
    }

    public static MergedSubLedgerEmployeeData negBlankName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        MergedSubLedgerEmployeeData d = baseBuilder(refs, slid, "", "FIN_SLE_NEG_NAME").build();
        d.setEmployeeName("");
        d.getMasterTestData().setTestcasename("Validation error: Name is required");
        return d;
    }

    public static MergedSubLedgerEmployeeData negBlankClass(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        MergedSubLedgerEmployeeData d = baseBuilder(refs, slid, "Sub Ledger Employee Blank Class", "FIN_SLE_NEG_CLS").build();
        d.setClassName("");
        d.getMasterTestData().setTestcasename("Validation error: Class Name is required");
        return d;
    }

    public static MergedSubLedgerEmployeeData negDuplicateId(SubLedgerLiveDbRefs refs) {
        MergedSubLedgerEmployeeData d = baseBuilder(refs, "SLE_DUPLICATE_TEST", "Sub Ledger Employee Duplicate", "FIN_SLE_NEG_DUP").build();
        d.getMasterTestData().setTestcasename("Validation error: Duplicate Employee ID");
        return d;
    }

    // ─── Boundary Templates ───────────────────────────────────────────────────

    public static MergedSubLedgerEmployeeData boundMaxLenName(SubLedgerLiveDbRefs refs) {
        String slid = SubLedgerIdGenerator.generateId(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
        String maxName = "A".repeat(100);
        return baseBuilder(refs, slid, maxName, "FIN_SLE_BND_NAME").build();
    }

    public static MergedSubLedgerEmployeeData boundMaxLenId(SubLedgerLiveDbRefs refs) {
        String maxId = "SE_" + "9".repeat(22); // 25 chars total
        return baseBuilder(refs, maxId, "Sub Ledger Employee Max Len ID", "FIN_SLE_BND_ID").build();
    }

    private static MergedSubLedgerEmployeeData.MergedSubLedgerEmployeeDataBuilder baseBuilder(
            SubLedgerLiveDbRefs refs, String slid, String name, String tcId) {

        return MergedSubLedgerEmployeeData.builder()
                .masterTestData(new MasterTestData("Scenario template for " + name, "Sub Ledger - Employee Master", 0, "", tcId, 1))
                .employeeId(slid)
                .employeeName(name)
                .alias("")
                .className(refs.getClassName())
                .arLedger(refs.getArApLedgerName())
                .chequeLabel(name)
                .panAvailable(true)
                .panNo(refs.getPanNo())
                .contactPerson("Pritam Chakraborty")
                .mobileNo("9830065432")
                .address(refs.getAddress())
                .city(refs.getCity())
                .pincode(refs.getPincode())
                .gstCategory("Unregistered")
                .tdsApplicable(false);
    }
}
