package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.pages.enums.master.CreditRuleViolationOption;
import com.gsl.pages.enums.master.MarkdownOnItemOption;
import com.gsl.pages.enums.master.OverdueActionOption;
import com.gsl.pages.enums.master.PopulateBasicPriceOption;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.Procurement.Setup.Vendor.*;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry;
import com.gsl.pages.pagecomponent.Common.subledger.finance.TdsRowEntry;
import com.gsl.pages.pagecomponent.Common.subledger.finance.TdsExceptionEntry;
import com.gsl.utils.Faker.FakerContext;
import com.gsl.utils.Faker.FakerUtils;
import com.gsl.utils.Faker.party.Completeness;
import com.gsl.utils.Faker.party.PartyDataFactory;
import com.gsl.utils.Faker.party.PartyProfile;

import java.math.BigDecimal;
import java.util.List;

/**
 * Builds {@link MergedProcurementVendorData} templates for each
 * {@link VendorScenarioType}
 * constant using live reference values from {@link SubLedgerLiveDbRefs}.
 */
public final class VendorTemplateLoader {

        private VendorTemplateLoader() {
        }

        public static MergedProcurementVendorData positiveMandatoryOnly(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                return baseBuilder(refs, slid, "Vendor Mandatory Only", "DB_VND_MANDATORY")
                                .procurementSettings(null)
                                .financeSettings(VendorFinanceSettings.builder()
                                                .testCaseId("DB_VND_MANDATORY")
                                                .panAvailable("Yes")
                                                .panNo(refs.getPanNo())
                                                .gstCategory(refs.getGstCategory())
                                                .build())
                                .build();
        }

        public static MergedProcurementVendorData positiveFullProcurement(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                PartyProfile profile = PartyDataFactory.generator().next(Completeness.FULL);
                refs.addLog("[Faker] Region=" + FakerContext.current().region() + ", Profile=" + profile.name());
                String recentDate = FakerUtils.randomRecentDate(365);

                return baseBuilder(refs, slid, profile.name(), "DB_VND_FULL")
                                .generalInformation(VendorGeneralInformation.builder()
                                                .testCaseId("DB_VND_FULL")
                                                .companyType("Others")
                                                .industryType("Others")
                                                .productType("Textiles")
                                                .brandName(profile.abbreviation())
                                                .directorOwnerName(profile.contactPerson())
                                                .className(refs.getClassName())
                                                .arLedger(refs.getArApLedgerName())
                                                .transporterName(refs.getTransporterName())
                                                .remarks(FakerUtils.randomRemarks())
                                                .contactPerson(profile.contactPerson())
                                                .mobileNo(profile.mobile())
                                                .officeNo1(profile.landline())
                                                .officeNo2(FakerUtils.randomPrefixedCode("03322", 6, 15))
                                                .officeNo3(FakerUtils.randomPrefixedCode("03323", 6, 15))
                                                .residenceNo(FakerUtils.randomPrefixedCode("03324", 6, 15))
                                                .faxNo(FakerUtils.randomPrefixedCode("03325", 6, 15))
                                                .address(profile.address())
                                                .city(refs.getCity())
                                                .district(null)
                                                .pincode(profile.pin())
                                                .email(profile.email())
                                                .alternativeEmail(FakerUtils.randomEmail())
                                                .website(profile.website())
                                                .shippingSameAsBilling(true)
                                                .build())
                                .procurementSettings(VendorProcurementSettings.builder()
                                                .testCaseId("DB_VND_FULL")
                                                .taxRegion(refs.getTaxRegion())
                                                .tradeGroup(refs.getTradeGroup())
                                                .purchaseTerm(refs.getPurchaseTerm())
                                                .purchaseForm("None")
                                                .dueDateBasis("Entry Date")
                                                .allowConsignment(true)
                                                .allowCashDiscount(true)
                                                .cashDiscountPct("2")
                                                .cashDiscountAllowedDays("10")
                                                .rspMarkupPct("10")
                                                .rspRoundOff("Upper Round Off")
                                                .rspMultiplesOf("1")
                                                .wspMarkupPct("8")
                                                .wspRoundOff("Upper Round Off")
                                                .wspMultiplesOf("0")
                                                .basicPriceOption(PopulateBasicPriceOption.AS_PER_BELOW_DEFINITION.label())
                                                .applyPct("5")
                                                .markdownOnItem(MarkdownOnItemOption.RSP.label())
                                                .priceRoundOff("Upper Value")
                                                .priceMultiplesOf(null)
                                                .poCurrency(refs.getPoCurrency())
                                                .deliverWithinDays("7")
                                                .bufferTimeDays("2")
                                                .poLimitAmount("50000")
                                                .logisticsApplicable(true)
                                                .gateEntryApplicable(true)
                                                .enableBaleWiseQty(false)
                                                .build())
                                .salesSettings(VendorSalesSettings.builder()
                                                .testCaseId("DB_VND_FULL")
                                                .agentName(refs.getAgentName())
                                                .commissionPct("5")
                                                .invoiceDueDateDays("15")
                                                .interestChargedPct("2")
                                                .creditRuleViolation(CreditRuleViolationOption.CREDIT_LIMIT_AND_OVERDUE)
                                                .creditLimit(new BigDecimal("100000"))
                                                .tolerancePct("5")
                                                .creditDays(30)
                                                .overdueAmount("25000")
                                                .logisticsApplicable(true)
                                                .build())
                                .productionSettings(VendorProductionSettings.builder()
                                                .testCaseId("DB_VND_FULL")
                                                .allowMfgUnitStockPoint(true)
                                                .maxOverdueDays("15")
                                                .overdueAction(OverdueActionOption.NO_RESTRICTION)
                                                .build())
                                .financeSettings(VendorFinanceSettings.builder()
                                                .testCaseId("DB_VND_FULL")
                                                .panAvailable("Yes")
                                                .panNo(profile.pan())
                                                .cinNo(FakerUtils.randomPrefixedCode("U12345WB2020PTC", 6, 21))
                                                .gstCategory(refs.getGstCategory())
                                                .gstinNo(refs.getGstinNo())
                                                .gstState("WEST BENGAL")
                                                .taxpayerType("Regular")
                                                .gstinStatus("Active")
                                                .gstinVerifiedOn(recentDate)
                                                .transporterId(null)
                                                .vatNo(FakerUtils.randomPrefixedCode("VAT", 6, 15))
                                                .vatDate(recentDate)
                                                .cstNo(FakerUtils.randomPrefixedCode("CST", 6, 15))
                                                .cstDate(recentDate)
                                                .exciseNo(FakerUtils.randomPrefixedCode("EXC", 6, 15))
                                                .exciseDate(recentDate)
                                                .serviceTaxNo(FakerUtils.randomPrefixedCode("ST", 6, 15))
                                                .serviceTaxDate(recentDate)
                                                .serviceTaxCategory("Advertising Agency Services")
                                                .ssiNo(FakerUtils.randomPrefixedCode("SSI", 6, 15))
                                                .microSmallEstdNo(FakerUtils.randomPrefixedCode("MSME", 6, 15))
                                                .bankName(profile.bankName())
                                                .bankAccountNo(profile.bankAccount())
                                                .bankIfscCode(profile.ifsc())
                                                .bankMicrCode(FakerUtils.randomPrefixedCode("700", 6, 9))
                                                .bankRtgsCode(profile.ifsc())
                                                .bankChequeLabel(profile.name())
                                                .purchaseLedger(refs.getPurchaseGlName())
                                                .purchaseReturnLedger(refs.getPurchaseReturnGlName())
                                                .tdsApplicable("Yes")
                                                .tdsSource(refs.getTdsSource())
                                                .tdsSection(refs.getTdsSection())
                                                .transactLedgers(List.of(
                                                                new TransactLedgerEntry("Directors Salary Payable", false, List.of()),
                                                                new TransactLedgerEntry("Site applicable", false, List.of("AFFIFA 1", "Hena Embroidery"))
                                                ))
                                                .tdsRows(List.of(
                                                                new TdsRowEntry("Hena Embroidery", "TDS ON RENT", "194I", List.of()),
                                                                new TdsRowEntry("Hena Embroidery", "TDS ON GOODS", "194Q", List.of(
                                                                                new TdsExceptionEntry("01/04/2026", "31/03/2027", "", "500000", "0")
                                                                ))
                                                ))
                                                .build())
                                .build();
        }

        public static MergedProcurementVendorData positiveWithTds194Q(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                return baseBuilder(refs, slid, "Vendor TDS 194Q", "DB_VND_TDS")
                                .financeSettings(VendorFinanceSettings.builder()
                                                .panAvailable("Yes")
                                                .panNo(refs.getPanNo())
                                                .gstCategory(refs.getGstCategory())
                                                .gstinNo(refs.getGstinNo())
                                                .tdsApplicable("Yes")
                                                .tdsSource(refs.getTdsSource())
                                                .tdsSection("194Q")
                                                .build())
                                .build();
        }

        public static MergedProcurementVendorData positiveGstRegistered(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                return baseBuilder(refs, slid, "Vendor GST Registered", "DB_VND_GST_REG")
                                .financeSettings(VendorFinanceSettings.builder()
                                                .panAvailable("Yes")
                                                .panNo(refs.getPanNo())
                                                .gstCategory("Registered")
                                                .gstinNo(refs.getGstinNo())
                                                .build())
                                .build();
        }

        public static MergedProcurementVendorData positiveGstUnregistered(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                return baseBuilder(refs, slid, "Vendor GST Unregistered", "DB_VND_GST_UNREG")
                                .financeSettings(VendorFinanceSettings.builder()
                                                .panAvailable("No")
                                                .gstCategory("Unregistered")
                                                .build())
                                .build();
        }

        public static MergedProcurementVendorData positiveShippingCopyBilling(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                return baseBuilder(refs, slid, "Vendor Shipping Copy Billing", "DB_VND_SHIP_COPY")
                                .build();
        }

        // ── Negative Templates ───────────────────────────────────────────────────

        public static MergedProcurementVendorData negBlankId(SubLedgerLiveDbRefs refs) {
                MergedProcurementVendorData d = baseBuilder(refs, "", "Vendor Blank ID", "DB_VND_NEG_ID").build();
                d.getMasterTestData().setTestcasename("Validation error: Vendor ID is required");
                return d;
        }

        public static MergedProcurementVendorData negBlankName(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                MergedProcurementVendorData d = baseBuilder(refs, slid, "", "DB_VND_NEG_NAME").build();
                d.getHeaderInformation().setVendorName("");
                d.getMasterTestData().setTestcasename("Validation error: Name is required");
                return d;
        }

        public static MergedProcurementVendorData negBlankClass(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                MergedProcurementVendorData d = baseBuilder(refs, slid, "Vendor Blank Class", "DB_VND_NEG_CLS").build();
                d.getGeneralInformation().setClassName("");
                d.getMasterTestData().setTestcasename("Validation error: Class Name is required");
                return d;
        }

        public static MergedProcurementVendorData negBlankArApLedger(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                MergedProcurementVendorData d = baseBuilder(refs, slid, "Vendor Blank Ledger", "DB_VND_NEG_GL").build();
                d.getGeneralInformation().setArLedger("");
                d.getMasterTestData().setTestcasename("Validation error: AR Ledger is required");
                return d;
        }

        public static MergedProcurementVendorData negDuplicateId(SubLedgerLiveDbRefs refs) {
                String dupId = (refs.getExistingSlid() != null && !refs.getExistingSlid().isBlank())
                                ? refs.getExistingSlid()
                                : "VND_DUPLICATE_TEST";
                MergedProcurementVendorData d = baseBuilder(refs, dupId, "Vendor Duplicate", "DB_VND_NEG_DUP").build();
                d.getMasterTestData().setTestcasename("Validation error: Duplicate Vendor ID");
                return d;
        }

        public static MergedProcurementVendorData negInvalidPan(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                MergedProcurementVendorData d = baseBuilder(refs, slid, "Vendor Invalid PAN", "DB_VND_NEG_PAN")
                                .financeSettings(VendorFinanceSettings.builder()
                                                .panAvailable("Yes")
                                                .panNo("INVALID_PAN")
                                                .build())
                                .build();
                d.getMasterTestData().setTestcasename("Validation error: Invalid PAN format");
                return d;
        }

        public static MergedProcurementVendorData negInvalidGstin(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                MergedProcurementVendorData d = baseBuilder(refs, slid, "Vendor Invalid GSTIN", "DB_VND_NEG_GSTIN")
                                .financeSettings(VendorFinanceSettings.builder()
                                                .panAvailable("Yes")
                                                .panNo(refs.getPanNo())
                                                .gstCategory("Registered Regular")
                                                .gstinNo("INVALID_GSTIN")
                                                .build())
                                .build();
                d.getMasterTestData().setTestcasename("Validation error: Invalid GSTIN");
                return d;
        }

        public static MergedProcurementVendorData negTdsNoSource(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                MergedProcurementVendorData d = baseBuilder(refs, slid, "Vendor TDS No Source", "DB_VND_NEG_TDS")
                                .financeSettings(VendorFinanceSettings.builder()
                                                .tdsApplicable("Yes")
                                                .tdsSource("")
                                                .build())
                                .build();
                d.getMasterTestData().setTestcasename("Validation error: TDS Source is required");
                return d;
        }

        // ── Boundary Templates ───────────────────────────────────────────────────

        public static MergedProcurementVendorData boundMaxLenName(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                String maxName = "A".repeat(100);
                return baseBuilder(refs, slid, maxName, "DB_VND_BND_NAME").build();
        }

        public static MergedProcurementVendorData boundMaxLenId(SubLedgerLiveDbRefs refs) {
                String maxId = SubLedgerIdGenerator.generateMaxLenId(com.gsl.enums.SubLedgerDomain.VENDOR);
                return baseBuilder(refs, maxId, "Vendor Max Len ID", "DB_VND_BND_ID").build();
        }

        public static MergedProcurementVendorData inlineEmailFormat(SubLedgerLiveDbRefs refs) {
                String slid = SubLedgerIdGenerator.generateVendorId();
                MergedProcurementVendorData data = baseBuilder(refs, slid, "Vendor Email Inline", "DB_VND_INL_EMAIL").build();
                if (data.getGeneralInformation() != null) {
                        data.getGeneralInformation().setEmail("invalid-email-format");
                }
                return data;
        }

        // -- Conditional-field templates (DependentFieldRule, plan section 7a) --

        /** Cash discount ON with both children filled (defaults from {@link VendorProcurementSettings}). */
        public static MergedProcurementVendorData posCashDiscOnWithPctDays(SubLedgerLiveDbRefs refs) {
                return cashDiscount(refs, "Vendor CashDisc On", "DB_VND_CD_ON", true, defaultPct(), defaultDays());
        }

        /** Cash discount OFF: children ignored (not typed), save must succeed. */
        public static MergedProcurementVendorData posCashDiscOff(SubLedgerLiveDbRefs refs) {
                return cashDiscount(refs, "Vendor CashDisc Off", "DB_VND_CD_OFF", false, defaultPct(), defaultDays());
        }

        public static MergedProcurementVendorData negCashDiscNoPct(SubLedgerLiveDbRefs refs) {
                return negCashDiscount(cashDiscount(refs, "Vendor CashDisc No Pct", "DB_VND_CD_NOPCT", true, "", defaultDays()),
                                "Validation error: Discount Percentage is required when Allow Cash Discount is on");
        }

        public static MergedProcurementVendorData negCashDiscNoDays(SubLedgerLiveDbRefs refs) {
                return negCashDiscount(cashDiscount(refs, "Vendor CashDisc No Days", "DB_VND_CD_NODAYS", true, defaultPct(), ""),
                                "Validation error: Allowed Days is required when Allow Cash Discount is on");
        }

        public static MergedProcurementVendorData negCashDiscNoPctNoDays(SubLedgerLiveDbRefs refs) {
                return negCashDiscount(cashDiscount(refs, "Vendor CashDisc No Pct Days", "DB_VND_CD_NONE", true, "", ""),
                                "Validation error: Discount Percentage and Allowed Days are required when Allow Cash Discount is on");
        }

        /** Logistics ON, Bale wise ON. */
        public static MergedProcurementVendorData posLogisticsOnBaleOn(SubLedgerLiveDbRefs refs) {
                return logistics(refs, "Vendor Logistics On Bale On", "DB_VND_LG_ON_BALE_ON", true, true);
        }

        /** Logistics ON, Bale wise OFF: proves the child is optional (save succeeds). */
        public static MergedProcurementVendorData posLogisticsOnBaleOff(SubLedgerLiveDbRefs refs) {
                return logistics(refs, "Vendor Logistics On Bale Off", "DB_VND_LG_ON_BALE_OFF", true, false);
        }

        public static MergedProcurementVendorData posLogisticsOff(SubLedgerLiveDbRefs refs) {
                return logistics(refs, "Vendor Logistics Off", "DB_VND_LG_OFF", false, false);
        }

        private static String defaultPct() {
                return VendorProcurementSettings.builder().build().getCashDiscountPct();
        }

        private static String defaultDays() {
                return VendorProcurementSettings.builder().build().getCashDiscountAllowedDays();
        }

        private static MergedProcurementVendorData cashDiscount(SubLedgerLiveDbRefs refs, String name, String tcId,
                        boolean allow, String pct, String days) {
                MergedProcurementVendorData d = baseBuilder(refs, SubLedgerIdGenerator.generateVendorId(), name, tcId).build();
                VendorProcurementSettings proc = d.getProcurementSettings();
                proc.setAllowCashDiscount(allow);
                proc.setCashDiscountPct(pct);
                proc.setCashDiscountAllowedDays(days);
                return d;
        }

        private static MergedProcurementVendorData negCashDiscount(MergedProcurementVendorData d, String testCaseName) {
                d.getMasterTestData().setTestcasename(testCaseName);
                return d;
        }

        private static MergedProcurementVendorData logistics(SubLedgerLiveDbRefs refs, String name, String tcId,
                        boolean applicable, boolean baleWise) {
                MergedProcurementVendorData d = baseBuilder(refs, SubLedgerIdGenerator.generateVendorId(), name, tcId).build();
                VendorProcurementSettings proc = d.getProcurementSettings();
                proc.setLogisticsApplicable(applicable);
                proc.setEnableBaleWiseQty(baleWise);
                return d;
        }

        private static MergedProcurementVendorData.MergedProcurementVendorDataBuilder baseBuilder(
                        SubLedgerLiveDbRefs refs, String slid, String name, String tcId) {

                return MergedProcurementVendorData.builder()
                                .masterTestData(new MasterTestData("Scenario template for " + name, "Vendor Master", 0,
                                                "", tcId, 1))
                                .headerInformation(VendorHeaderInformation.builder()
                                                .testCaseId(tcId)
                                                .vendorId(slid)
                                                .vendorName(name)
                                                .alias(SubLedgerIdGenerator.generateAlias(slid))
                                                .build())
                                .generalInformation(VendorGeneralInformation.builder()
                                                .testCaseId(tcId)
                                                .companyType("Others")
                                                .industryType("Others")
                                                .className(refs.getClassName())
                                                .arLedger(refs.getArApLedgerName())
                                                .contactPerson("Rajesh Sharma")
                                                .mobileNo("9830012345")
                                                .address(refs.getAddress())
                                                .city(refs.getCity())
                                                .pincode(refs.getPincode())
                                                .email("rajesh@vendorcorp.com")
                                                .build())
                                .procurementSettings(VendorProcurementSettings.builder()
                                                .testCaseId(tcId)
                                                .taxRegion(refs.getTaxRegion())
                                                .tradeGroup(refs.getTradeGroup())
                                                .purchaseTerm(refs.getPurchaseTerm())
                                                .build())
                                .financeSettings(VendorFinanceSettings.builder()
                                                .testCaseId(tcId)
                                                .panAvailable("Yes")
                                                .panNo(refs.getPanNo())
                                                .gstCategory(refs.getGstCategory())
                                                .gstinNo(refs.getGstinNo())
                                                .purchaseLedger(refs.getPurchaseGlName())
                                                .tdsApplicable("No")
                                                .build());
        }
}
