package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.pages.SalesDistribution.Setup.CustomerAdd;
import com.gsl.testdata.dto.MergedSalesCustomerData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Scenario constants for Sales Customer Master creation tests.
 * Follows {@code <KIND>_<COVERAGE>_<SUBJECT>} naming with {@link ScenarioMeta}.
 */
public enum CustomerScenarioType implements
        SubLedgerScenarioType<MergedSalesCustomerData, CustomerAdd, SubLedgerLiveDbRefs>,
        ScenarioMeta {

    // ─── Positive Scenarios ───────────────────────────────────────────────────

    POSITIVE_UI_AND_BUSINESS_MANDATORY(
            Kind.POSITIVE, Coverage.UI_AND_BUSINESS_MANDATORY,
            Set.of("General", "Finance"),
            "Customer is created with all UI and business mandatory fields",
            CustomerTemplateLoader::positiveMandatoryOnly,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_ALL_FIELDS(
            Kind.POSITIVE, Coverage.ALL_FIELDS,
            Set.of("General", "Sales", "Finance"),
            "Customer is created with all active General, Sales, Statutory, Bank, and General Ledger fields",
            CustomerTemplateLoader::positiveAllFields,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_SALES(
            Kind.POSITIVE, Coverage.TAB_FULL_SALES,
            Set.of("General", "Sales", "Finance"),
            "Customer is created with full Sales tab document, agent, credit, and logistics settings",
            CustomerTemplateLoader::positiveFullSales,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_FINANCE_GST_REGISTERED(
            Kind.POSITIVE, Coverage.TAB_FULL_FINANCE,
            Set.of("General", "Finance"),
            "Customer is created with Registered Regular GST details",
            CustomerTemplateLoader::positiveGstRegistered,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_FINANCE_GST_UNREGISTERED(
            Kind.POSITIVE, Coverage.TAB_FULL_FINANCE,
            Set.of("General", "Finance"),
            "Customer is created with Unregistered GST details",
            CustomerTemplateLoader::positiveGstUnregistered,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    // ─── Negative Scenarios ───────────────────────────────────────────────────

    NEGATIVE_UI_MANDATORY_BLANK_ID(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Customer creation fails validation when Customer ID is blank",
            CustomerTemplateLoader::negBlankId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_UI_MANDATORY_BLANK_NAME(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Customer creation fails validation when Customer Name is blank",
            CustomerTemplateLoader::negBlankName,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_UI_MANDATORY_BLANK_CLASS(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Customer creation fails validation when Class Name is blank",
            CustomerTemplateLoader::negBlankClass,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_UI_MANDATORY_BLANK_AR_LEDGER(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Customer creation fails validation when AR Ledger is blank",
            CustomerTemplateLoader::negBlankArApLedger,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_BUSINESS_MANDATORY_DUPLICATE_ID(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of("General"),
            "Customer creation fails validation when Customer ID already exists",
            CustomerTemplateLoader::negDuplicateId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_BUSINESS_MANDATORY_INVALID_PAN(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of("General", "Finance"),
            "Customer creation fails validation when PAN format is invalid",
            CustomerTemplateLoader::negInvalidPan,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_BUSINESS_MANDATORY_INVALID_GSTIN(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of("General", "Finance"),
            "Customer creation fails validation when GSTIN format is invalid",
            CustomerTemplateLoader::negInvalidGstin,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    // ─── Boundary Scenarios ───────────────────────────────────────────────────

    BOUNDARY_ALL_FIELDS_MAX_LEN_NAME(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of("General", "Finance"),
            "Customer handles maximum length Customer Name",
            CustomerTemplateLoader::boundMaxLenName,
            SubLedgerPredicateFactory.boundaryPassBehavior()
    ),

    BOUNDARY_ALL_FIELDS_MAX_LEN_ID(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of("General", "Finance"),
            "Customer handles maximum length Customer ID",
            CustomerTemplateLoader::boundMaxLenId,
            SubLedgerPredicateFactory.boundaryPassBehavior()
    );

    private static final Map<String, CustomerScenarioType> LEGACY_ALIASES = Map.ofEntries(
            Map.entry("POSITIVE_MANDATORY_ONLY", POSITIVE_UI_AND_BUSINESS_MANDATORY),
            Map.entry("POSITIVE_FULL_SALES", POSITIVE_TAB_FULL_SALES),
            Map.entry("POSITIVE_GST_REGISTERED", POSITIVE_TAB_FULL_FINANCE_GST_REGISTERED),
            Map.entry("POSITIVE_GST_UNREGISTERED", POSITIVE_TAB_FULL_FINANCE_GST_UNREGISTERED),
            Map.entry("POSITIVE_SHIPPING_COPY_BILLING", POSITIVE_UI_AND_BUSINESS_MANDATORY),
            Map.entry("NEG_BLANK_ID", NEGATIVE_UI_MANDATORY_BLANK_ID),
            Map.entry("NEG_BLANK_NAME", NEGATIVE_UI_MANDATORY_BLANK_NAME),
            Map.entry("NEG_BLANK_CLASS", NEGATIVE_UI_MANDATORY_BLANK_CLASS),
            Map.entry("NEG_BLANK_AR_AP_LEDGER", NEGATIVE_UI_MANDATORY_BLANK_AR_LEDGER),
            Map.entry("NEG_DUPLICATE_ID", NEGATIVE_BUSINESS_MANDATORY_DUPLICATE_ID),
            Map.entry("NEG_INVALID_PAN", NEGATIVE_BUSINESS_MANDATORY_INVALID_PAN),
            Map.entry("NEG_INVALID_GSTIN", NEGATIVE_BUSINESS_MANDATORY_INVALID_GSTIN),
            Map.entry("BOUND_MAX_LEN_NAME", BOUNDARY_ALL_FIELDS_MAX_LEN_NAME),
            Map.entry("BOUND_MAX_LEN_ID", BOUNDARY_ALL_FIELDS_MAX_LEN_ID)
    );

    private final Kind kind;
    private final Coverage coverage;
    private final Set<String> tabs;
    private final String description;
    private final Function<SubLedgerLiveDbRefs, MergedSalesCustomerData> templateLoader;
    private final Supplier<BiPredicate<MergedSalesCustomerData, CustomerAdd>> behaviorSupplier;

    CustomerScenarioType(
            Kind kind,
            Coverage coverage,
            Set<String> tabs,
            String description,
            Function<SubLedgerLiveDbRefs, MergedSalesCustomerData> templateLoader,
            Supplier<BiPredicate<MergedSalesCustomerData, CustomerAdd>> behaviorSupplier) {
        this.kind = kind;
        this.coverage = coverage;
        this.tabs = tabs;
        this.description = description;
        this.templateLoader = templateLoader;
        this.behaviorSupplier = behaviorSupplier;
    }

    @Override public Kind kind() { return kind; }
    @Override public Coverage coverage() { return coverage; }
    @Override public Set<String> tabs() { return tabs; }
    @Override public String description() { return description; }

    public static CustomerScenarioType fromNameOrAlias(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String key = raw.trim().toUpperCase();
        CustomerScenarioType alias = LEGACY_ALIASES.get(key);
        if (alias != null) return alias;
        return CustomerScenarioType.valueOf(key);
    }

    @Override
    public MergedSalesCustomerData loadData(SubLedgerLiveDbRefs refs) {
        MergedSalesCustomerData data = templateLoader.apply(refs);
        if (data != null) {
            data.setScenarioType(this);
        }
        return data;
    }

    @Override
    public boolean execute(MergedSalesCustomerData data, CustomerAdd page) {
        return behaviorSupplier.get().test(data, page);
    }
}
