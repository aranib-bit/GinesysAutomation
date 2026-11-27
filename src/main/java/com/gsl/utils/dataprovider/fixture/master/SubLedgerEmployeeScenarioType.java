package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.pages.Finance.Setup.SubLedgerEmployeeAdd;
import com.gsl.testdata.dto.MergedSubLedgerEmployeeData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Scenario constants for Finance Sub Ledger - Employees master creation tests.
 * Follows {@code <KIND>_<COVERAGE>_<SUBJECT>} naming with {@link ScenarioMeta}.
 */
public enum SubLedgerEmployeeScenarioType implements
        SubLedgerScenarioType<MergedSubLedgerEmployeeData, SubLedgerEmployeeAdd, SubLedgerLiveDbRefs>,
        ScenarioMeta {

    // ─── Positive Scenarios ───────────────────────────────────────────────────

    POSITIVE_UI_AND_BUSINESS_MANDATORY(
            Kind.POSITIVE, Coverage.UI_AND_BUSINESS_MANDATORY,
            Set.of("General"),
            "Sub Ledger - Employees is created with all UI and business mandatory fields",
            SubLedgerEmployeeTemplateLoader::positiveMandatoryOnly,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_ALL_FIELDS(
            Kind.POSITIVE, Coverage.ALL_FIELDS,
            Set.of("General", "Finance"),
            "Sub Ledger - Employees is created with all General, GST, Billing, Shipping, and Finance fields",
            SubLedgerEmployeeTemplateLoader::positiveAllFields,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_GENERAL_GST(
            Kind.POSITIVE, Coverage.TAB_FULL_GENERAL,
            Set.of("General"),
            "Sub Ledger - Employees is created with Registered Regular GST details on General tab",
            SubLedgerEmployeeTemplateLoader::positiveWithGst,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_GENERAL_PAN(
            Kind.POSITIVE, Coverage.TAB_FULL_GENERAL,
            Set.of("General"),
            "Sub Ledger - Employees is created with PAN details on General tab",
            SubLedgerEmployeeTemplateLoader::positiveWithPan,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_GENERAL_SHIPPING(
            Kind.POSITIVE, Coverage.TAB_FULL_GENERAL,
            Set.of("General"),
            "Sub Ledger - Employees is created with Shipping Details copied from Billing",
            SubLedgerEmployeeTemplateLoader::positiveShippingCopyBilling,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    // ─── Negative Scenarios ───────────────────────────────────────────────────

    NEGATIVE_UI_MANDATORY_BLANK_ID(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Sub Ledger - Employees creation fails validation when Employee ID is blank",
            SubLedgerEmployeeTemplateLoader::negBlankId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_UI_MANDATORY_BLANK_NAME(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Sub Ledger - Employees creation fails validation when Name is blank",
            SubLedgerEmployeeTemplateLoader::negBlankName,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_UI_MANDATORY_BLANK_CLASS(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Sub Ledger - Employees creation fails validation when Class Name is blank",
            SubLedgerEmployeeTemplateLoader::negBlankClass,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_BUSINESS_MANDATORY_DUPLICATE_ID(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of("General"),
            "Sub Ledger - Employees creation fails validation when Employee ID already exists",
            SubLedgerEmployeeTemplateLoader::negDuplicateId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    // ─── Boundary Scenarios ───────────────────────────────────────────────────

    BOUNDARY_ALL_FIELDS_MAX_LEN_NAME(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of("General"),
            "Sub Ledger - Employees handles maximum length Name",
            SubLedgerEmployeeTemplateLoader::boundMaxLenName,
            SubLedgerPredicateFactory.boundaryPassBehavior()
    ),

    BOUNDARY_ALL_FIELDS_MAX_LEN_ID(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of("General"),
            "Sub Ledger - Employees handles maximum length Employee ID",
            SubLedgerEmployeeTemplateLoader::boundMaxLenId,
            SubLedgerPredicateFactory.boundaryPassBehavior()
    );

    private static final Map<String, SubLedgerEmployeeScenarioType> LEGACY_ALIASES = Map.ofEntries(
            Map.entry("POSITIVE_MANDATORY_ONLY", POSITIVE_UI_AND_BUSINESS_MANDATORY),
            Map.entry("POSITIVE_WITH_GST", POSITIVE_TAB_FULL_GENERAL_GST),
            Map.entry("POSITIVE_WITH_PAN", POSITIVE_TAB_FULL_GENERAL_PAN),
            Map.entry("POSITIVE_SHIPPING_COPY_BILLING", POSITIVE_TAB_FULL_GENERAL_SHIPPING),
            Map.entry("NEG_BLANK_ID", NEGATIVE_UI_MANDATORY_BLANK_ID),
            Map.entry("NEG_BLANK_NAME", NEGATIVE_UI_MANDATORY_BLANK_NAME),
            Map.entry("NEG_BLANK_CLASS", NEGATIVE_UI_MANDATORY_BLANK_CLASS),
            Map.entry("NEG_DUPLICATE_ID", NEGATIVE_BUSINESS_MANDATORY_DUPLICATE_ID),
            Map.entry("BOUND_MAX_LEN_NAME", BOUNDARY_ALL_FIELDS_MAX_LEN_NAME),
            Map.entry("BOUND_MAX_LEN_ID", BOUNDARY_ALL_FIELDS_MAX_LEN_ID)
    );

    private final Kind kind;
    private final Coverage coverage;
    private final Set<String> tabs;
    private final String description;
    private final Function<SubLedgerLiveDbRefs, MergedSubLedgerEmployeeData> templateLoader;
    private final Supplier<BiPredicate<MergedSubLedgerEmployeeData, SubLedgerEmployeeAdd>> behaviorSupplier;

    SubLedgerEmployeeScenarioType(
            Kind kind,
            Coverage coverage,
            Set<String> tabs,
            String description,
            Function<SubLedgerLiveDbRefs, MergedSubLedgerEmployeeData> templateLoader,
            Supplier<BiPredicate<MergedSubLedgerEmployeeData, SubLedgerEmployeeAdd>> behaviorSupplier) {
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

    public static SubLedgerEmployeeScenarioType fromNameOrAlias(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String key = raw.trim().toUpperCase();
        SubLedgerEmployeeScenarioType alias = LEGACY_ALIASES.get(key);
        if (alias != null) return alias;
        return SubLedgerEmployeeScenarioType.valueOf(key);
    }

    @Override
    public MergedSubLedgerEmployeeData loadData(SubLedgerLiveDbRefs refs) {
        MergedSubLedgerEmployeeData data = templateLoader.apply(refs);
        if (data != null) {
            data.setScenarioType(this);
        }
        return data;
    }

    @Override
    public boolean execute(MergedSubLedgerEmployeeData data, SubLedgerEmployeeAdd page) {
        return behaviorSupplier.get().test(data, page);
    }
}
