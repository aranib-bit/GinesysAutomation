package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.Procurement.Setup.VendorAdd;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Scenario constants for Vendor Master creation tests following
 * {@code <KIND>_<COVERAGE>_<SUBJECT>} naming ({@code SCENARIO_NAMING_AND_COVERAGE_GUIDE.md}).
 * Never uses {@code POS_} (reserved for Point of Sale / Stores operations).
 */
public enum VendorScenarioType implements
        SubLedgerScenarioType<MergedProcurementVendorData, VendorAdd, SubLedgerLiveDbRefs> {

    // ─── Positive Scenarios ───────────────────────────────────────────────────

    POSITIVE_UI_AND_BUSINESS_MANDATORY(
            Kind.POSITIVE, Coverage.UI_AND_BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully with UI and business mandatory fields only.",
            VendorTemplateLoader::positiveMandatoryOnly,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_ALL_FIELDS(
            Kind.POSITIVE, Coverage.ALL_FIELDS,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.SALES.label(),
                    SubLedgerTab.PRODUCTION.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully with all active tab fields, dependent rules, GL sites, and TDS exceptions.",
            VendorTemplateLoader::positiveFullProcurement,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_BUSINESS_MANDATORY_TDS_194Q(
            Kind.POSITIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully with TDS 194Q configuration.",
            VendorTemplateLoader::positiveWithTds194Q,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_BUSINESS_MANDATORY_GST_REGISTERED(
            Kind.POSITIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully with Registered GST Category and valid GSTIN.",
            VendorTemplateLoader::positiveGstRegistered,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_UI_AND_BUSINESS_MANDATORY_GST_UNREGISTERED(
            Kind.POSITIVE, Coverage.UI_AND_BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully with Unregistered GST Category.",
            VendorTemplateLoader::positiveGstUnregistered,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_TAB_FULL_GENERAL_SHIPPING_COPY_BILLING(
            Kind.POSITIVE, Coverage.TAB_FULL_GENERAL,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully when Shipping Details copies Billing Details.",
            VendorTemplateLoader::positiveShippingCopyBilling,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    // ─── Negative Scenarios ───────────────────────────────────────────────────

    NEGATIVE_UI_MANDATORY_BLANK_ID(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label()),
            "Verify that saving Vendor with blank Vendor ID shows '" + SubLedgerNegativeValidation.BLANK_ID.expectedSummary() + "'.",
            VendorTemplateLoader::negBlankId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.BLANK_ID),

    NEGATIVE_UI_MANDATORY_BLANK_NAME(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label()),
            "Verify that saving Vendor with blank Name shows '" + SubLedgerNegativeValidation.BLANK_NAME.expectedSummary() + "'.",
            VendorTemplateLoader::negBlankName,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.BLANK_NAME),

    NEGATIVE_UI_MANDATORY_BLANK_CLASS(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label()),
            "Verify that saving Vendor without Class Name shows '" + SubLedgerNegativeValidation.BLANK_CLASS.expectedSummary() + "'.",
            VendorTemplateLoader::negBlankClass,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.BLANK_CLASS),

    NEGATIVE_UI_MANDATORY_BLANK_AR_AP_LEDGER(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label()),
            "Verify that saving Vendor without AR/AP Ledger shows '" + SubLedgerNegativeValidation.BLANK_AR_AP_LEDGER.expectedSummary() + "'.",
            VendorTemplateLoader::negBlankArApLedger,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.BLANK_AR_AP_LEDGER),

    NEGATIVE_UI_MANDATORY_DUPLICATE_ID(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of(SubLedgerTab.GENERAL.label()),
            "Verify that saving Vendor with a duplicate Vendor ID shows '" + SubLedgerNegativeValidation.DUPLICATE_ID.expectedSummary() + "'.",
            VendorTemplateLoader::negDuplicateId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.DUPLICATE_ID) {
        @Override
        public boolean isDuplicate() {
            return true;
        }
    },

    NEGATIVE_BUSINESS_MANDATORY_INVALID_PAN(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.FINANCE.label()),
            "Verify that saving Vendor with invalid PAN format shows '" + SubLedgerNegativeValidation.INVALID_PAN.expectedSummary() + "'.",
            VendorTemplateLoader::negInvalidPan,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.INVALID_PAN),

    NEGATIVE_BUSINESS_MANDATORY_INVALID_GSTIN(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.FINANCE.label()),
            "Verify that saving Vendor with invalid GSTIN format shows '" + SubLedgerNegativeValidation.INVALID_GSTIN.expectedSummary() + "'.",
            VendorTemplateLoader::negInvalidGstin,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.INVALID_GSTIN),

    NEGATIVE_BUSINESS_MANDATORY_TDS_NO_SOURCE(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.FINANCE.label()),
            "Verify that saving Vendor with TDS Applicable ON and blank TDS Source shows '" + SubLedgerNegativeValidation.TDS_NO_SOURCE.expectedSummary() + "'.",
            VendorTemplateLoader::negTdsNoSource,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.TDS_NO_SOURCE),

    // ─── Boundary & Inline Scenarios ──────────────────────────────────────────

    BOUNDARY_ALL_FIELDS_MAX_LEN_NAME(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully with maximum allowed length Name.",
            VendorTemplateLoader::boundMaxLenName,
            SubLedgerPredicateFactory.boundaryPassBehavior()),

    BOUNDARY_ALL_FIELDS_MAX_LEN_ID(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of(SubLedgerTab.GENERAL.label(), SubLedgerTab.PROCUREMENT.label(), SubLedgerTab.FINANCE.label()),
            "Verify that Vendor is created successfully with maximum allowed length Vendor ID.",
            VendorTemplateLoader::boundMaxLenId,
            SubLedgerPredicateFactory.boundaryPassBehavior()),

    INLINE_TAB_FULL_GENERAL_EMAIL_FORMAT(
            Kind.INLINE, Coverage.TAB_FULL_GENERAL,
            Set.of(SubLedgerTab.GENERAL.label()),
            "Verify that entering an invalid Email format triggers '" + SubLedgerNegativeValidation.INVALID_EMAIL.expectedSummary() + "'.",
            VendorTemplateLoader::inlineEmailFormat,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.INVALID_EMAIL),

    // ─── Conditional-Field Rules (DependentFieldRule) ─────────────────────────

    POSITIVE_BUSINESS_MANDATORY_CASHDISC_ON_WITH_PCT_DAYS(
            Kind.POSITIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that Vendor is created successfully when Allow Cash Discount is ON with Discount % and Allowed Days.",
            VendorTemplateLoader::posCashDiscOnWithPctDays,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_BUSINESS_MANDATORY_CASHDISC_OFF(
            Kind.POSITIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that Vendor is created successfully when Allow Cash Discount is OFF.",
            VendorTemplateLoader::posCashDiscOff,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_BUSINESS_MANDATORY_LOGISTICS_ON_BALE_ON(
            Kind.POSITIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that Vendor is created successfully with Logistics Applicable ON and Enable Bale wise Quantity ON.",
            VendorTemplateLoader::posLogisticsOnBaleOn,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_BUSINESS_MANDATORY_LOGISTICS_ON_BALE_OFF(
            Kind.POSITIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that Vendor is created successfully with Logistics Applicable ON and Enable Bale wise Quantity OFF.",
            VendorTemplateLoader::posLogisticsOnBaleOff,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    POSITIVE_BUSINESS_MANDATORY_LOGISTICS_OFF(
            Kind.POSITIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that Vendor is created successfully with Logistics Applicable OFF.",
            VendorTemplateLoader::posLogisticsOff,
            SubLedgerPredicateFactory.positiveCreateBehavior()),

    NEGATIVE_BUSINESS_MANDATORY_CASHDISC_NO_PCT(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that saving Vendor with Allow Cash Discount ON and blank Discount % shows '" + SubLedgerNegativeValidation.NEG_CASHDISC_PCT_REQUIRED.expectedSummary() + "'.",
            VendorTemplateLoader::negCashDiscNoPct,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.NEG_CASHDISC_PCT_REQUIRED),

    NEGATIVE_BUSINESS_MANDATORY_CASHDISC_NO_DAYS(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that saving Vendor with Allow Cash Discount ON and blank Allowed Days shows '" + SubLedgerNegativeValidation.NEG_CASHDISC_DAYS_REQUIRED.expectedSummary() + "'.",
            VendorTemplateLoader::negCashDiscNoDays,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.NEG_CASHDISC_DAYS_REQUIRED),

    NEGATIVE_BUSINESS_MANDATORY_CASHDISC_NO_PCT_NO_DAYS(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of(SubLedgerTab.PROCUREMENT.label()),
            "Verify that saving Vendor with Allow Cash Discount ON and both Discount % and Days blank shows '" + SubLedgerNegativeValidation.NEG_CASHDISC_PCT_REQUIRED.expectedSummary() + "'.",
            VendorTemplateLoader::negCashDiscNoPctNoDays,
            SubLedgerPredicateFactory.negativeFormValidationBehavior(),
            SubLedgerNegativeValidation.NEG_CASHDISC_PCT_REQUIRED);

    private static final Map<String, VendorScenarioType> LEGACY_ALIASES = Map.ofEntries(
            Map.entry("POSITIVE_MANDATORY_ONLY", POSITIVE_UI_AND_BUSINESS_MANDATORY),
            Map.entry("POSITIVE_FULL_PROCUREMENT", POSITIVE_ALL_FIELDS),
            Map.entry("POSITIVE_WITH_TDS_194Q", POSITIVE_BUSINESS_MANDATORY_TDS_194Q),
            Map.entry("POSITIVE_GST_REGISTERED", POSITIVE_BUSINESS_MANDATORY_GST_REGISTERED),
            Map.entry("POSITIVE_GST_UNREGISTERED", POSITIVE_UI_AND_BUSINESS_MANDATORY_GST_UNREGISTERED),
            Map.entry("POSITIVE_SHIPPING_COPY_BILLING", POSITIVE_TAB_FULL_GENERAL_SHIPPING_COPY_BILLING),
            Map.entry("NEG_BLANK_ID", NEGATIVE_UI_MANDATORY_BLANK_ID),
            Map.entry("NEG_BLANK_NAME", NEGATIVE_UI_MANDATORY_BLANK_NAME),
            Map.entry("NEG_BLANK_CLASS", NEGATIVE_UI_MANDATORY_BLANK_CLASS),
            Map.entry("NEG_BLANK_AR_AP_LEDGER", NEGATIVE_UI_MANDATORY_BLANK_AR_AP_LEDGER),
            Map.entry("NEG_DUPLICATE_ID", NEGATIVE_UI_MANDATORY_DUPLICATE_ID),
            Map.entry("NEG_INVALID_PAN", NEGATIVE_BUSINESS_MANDATORY_INVALID_PAN),
            Map.entry("NEG_INVALID_GSTIN", NEGATIVE_BUSINESS_MANDATORY_INVALID_GSTIN),
            Map.entry("NEG_TDS_NO_SOURCE", NEGATIVE_BUSINESS_MANDATORY_TDS_NO_SOURCE),
            Map.entry("BOUND_MAX_LEN_NAME", BOUNDARY_ALL_FIELDS_MAX_LEN_NAME),
            Map.entry("BOUND_MAX_LEN_ID", BOUNDARY_ALL_FIELDS_MAX_LEN_ID),
            Map.entry("INLINE_EMAIL_FORMAT", INLINE_TAB_FULL_GENERAL_EMAIL_FORMAT),
            Map.entry("POS_CASHDISC_ON_WITH_PCT_DAYS", POSITIVE_BUSINESS_MANDATORY_CASHDISC_ON_WITH_PCT_DAYS),
            Map.entry("POS_CASHDISC_OFF", POSITIVE_BUSINESS_MANDATORY_CASHDISC_OFF),
            Map.entry("POS_LOGISTICS_ON_BALE_ON", POSITIVE_BUSINESS_MANDATORY_LOGISTICS_ON_BALE_ON),
            Map.entry("POS_LOGISTICS_ON_BALE_OFF", POSITIVE_BUSINESS_MANDATORY_LOGISTICS_ON_BALE_OFF),
            Map.entry("POS_LOGISTICS_OFF", POSITIVE_BUSINESS_MANDATORY_LOGISTICS_OFF),
            Map.entry("NEG_CASHDISC_NO_PCT", NEGATIVE_BUSINESS_MANDATORY_CASHDISC_NO_PCT),
            Map.entry("NEG_CASHDISC_NO_DAYS", NEGATIVE_BUSINESS_MANDATORY_CASHDISC_NO_DAYS),
            Map.entry("NEG_CASHDISC_NO_PCT_NO_DAYS", NEGATIVE_BUSINESS_MANDATORY_CASHDISC_NO_PCT_NO_DAYS)
    );

    private final Kind kind;
    private final Coverage coverage;
    private final Set<String> tabs;
    private final String description;
    private final Function<SubLedgerLiveDbRefs, MergedProcurementVendorData> templateLoader;
    private final Supplier<BiPredicate<MergedProcurementVendorData, VendorAdd>> behaviorSupplier;
    private final SubLedgerNegativeValidation negativeValidation;

    VendorScenarioType(
            Kind kind,
            Coverage coverage,
            Set<String> tabs,
            String description,
            Function<SubLedgerLiveDbRefs, MergedProcurementVendorData> templateLoader,
            Supplier<BiPredicate<MergedProcurementVendorData, VendorAdd>> behaviorSupplier) {
        this(kind, coverage, tabs, description, templateLoader, behaviorSupplier, null);
    }

    VendorScenarioType(
            Kind kind,
            Coverage coverage,
            Set<String> tabs,
            String description,
            Function<SubLedgerLiveDbRefs, MergedProcurementVendorData> templateLoader,
            Supplier<BiPredicate<MergedProcurementVendorData, VendorAdd>> behaviorSupplier,
            SubLedgerNegativeValidation negativeValidation) {
        this.kind = kind;
        this.coverage = coverage;
        this.tabs = tabs;
        this.description = description;
        this.templateLoader = templateLoader;
        this.behaviorSupplier = behaviorSupplier;
        this.negativeValidation = negativeValidation;
    }

    @Override public Kind kind() { return kind; }
    @Override public Coverage coverage() { return coverage; }
    @Override public Set<String> tabs() { return tabs; }
    @Override public String description() { return description; }

    public boolean isConditionalRuleScenario() {
        return name().contains("_CASHDISC_") || name().contains("_LOGISTICS_");
    }

    @Override
    public MergedProcurementVendorData loadData(SubLedgerLiveDbRefs refs) {
        MergedProcurementVendorData data = templateLoader.apply(refs);
        if (data != null) {
            data.setScenarioType(this);
        }
        return data;
    }

    @Override
    public boolean execute(MergedProcurementVendorData data, VendorAdd page) {
        return behaviorSupplier.get().test(data, page);
    }

    @Override
    public SubLedgerNegativeValidation getNegativeValidation() {
        return negativeValidation;
    }

    /** Resolves either a canonical constant name or a legacy alias (for CLI/Excel compatibility). */
    public static VendorScenarioType fromNameOrAlias(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Blank VendorScenarioType name");
        }
        String key = raw.trim().toUpperCase();
        VendorScenarioType alias = LEGACY_ALIASES.get(key);
        if (alias != null) {
            return alias;
        }
        return VendorScenarioType.valueOf(key);
    }
}
