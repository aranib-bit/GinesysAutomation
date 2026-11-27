package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.pages.SalesDistribution.Setup.ChannelAdd;
import com.gsl.testdata.dto.MergedSalesChannelData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Scenario constants for Sales Channel Master creation tests.
 * Follows {@code <KIND>_<COVERAGE>_<SUBJECT>} naming with {@link ScenarioMeta}.
 */
public enum ChannelScenarioType implements
        SubLedgerScenarioType<MergedSalesChannelData, ChannelAdd, SubLedgerLiveDbRefs>,
        ScenarioMeta {

    // ─── Positive Scenarios ───────────────────────────────────────────────────

    POSITIVE_UI_AND_BUSINESS_MANDATORY(
            Kind.POSITIVE, Coverage.UI_AND_BUSINESS_MANDATORY,
            Set.of("General", "Finance"),
            "Channel is created with all UI and business mandatory fields",
            ChannelTemplateLoader::positiveMandatoryOnly,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_ALL_FIELDS(
            Kind.POSITIVE, Coverage.ALL_FIELDS,
            Set.of("General", "Finance"),
            "Channel is created with all General, Marketplace, Billing, Statutory, Bank, and General Ledger fields",
            ChannelTemplateLoader::positiveAllFields,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_GENERAL_MARKETPLACE(
            Kind.POSITIVE, Coverage.TAB_FULL_GENERAL,
            Set.of("General", "Finance"),
            "Marketplace Channel is created with Marketplace code, PAN, and GST details",
            ChannelTemplateLoader::positiveMarketplace,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    POSITIVE_TAB_FULL_FINANCE_GST(
            Kind.POSITIVE, Coverage.TAB_FULL_FINANCE,
            Set.of("General", "Finance"),
            "Channel is created with Registered Regular GST details",
            ChannelTemplateLoader::positiveGstRegistered,
            SubLedgerPredicateFactory.positiveCreateBehavior()
    ),

    // ─── Negative Scenarios ───────────────────────────────────────────────────

    NEGATIVE_UI_MANDATORY_BLANK_ID(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Channel creation fails validation when Channel ID is blank",
            ChannelTemplateLoader::negBlankId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_UI_MANDATORY_BLANK_NAME(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Channel creation fails validation when Channel Name is blank",
            ChannelTemplateLoader::negBlankName,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_UI_MANDATORY_BLANK_CLASS(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Channel creation fails validation when Class Name is blank",
            ChannelTemplateLoader::negBlankClass,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    NEGATIVE_BUSINESS_MANDATORY_DUPLICATE_ID(
            Kind.NEGATIVE, Coverage.BUSINESS_MANDATORY,
            Set.of("General"),
            "Channel creation fails validation when Channel ID already exists",
            ChannelTemplateLoader::negDuplicateId,
            SubLedgerPredicateFactory.negativeFormValidationBehavior()
    ),

    // ─── Boundary Scenarios ───────────────────────────────────────────────────

    BOUNDARY_ALL_FIELDS_MAX_LEN_NAME(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of("General", "Finance"),
            "Channel handles maximum length Channel Name",
            ChannelTemplateLoader::boundMaxLenName,
            SubLedgerPredicateFactory.boundaryPassBehavior()
    ),

    BOUNDARY_ALL_FIELDS_MAX_LEN_ID(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of("General", "Finance"),
            "Channel handles maximum length Channel ID",
            ChannelTemplateLoader::boundMaxLenId,
            SubLedgerPredicateFactory.boundaryPassBehavior()
    );

    private static final Map<String, ChannelScenarioType> LEGACY_ALIASES = Map.ofEntries(
            Map.entry("POSITIVE_MANDATORY_ONLY", POSITIVE_UI_AND_BUSINESS_MANDATORY),
            Map.entry("POSITIVE_MARKETPLACE", POSITIVE_TAB_FULL_GENERAL_MARKETPLACE),
            Map.entry("POSITIVE_GST_REGISTERED", POSITIVE_TAB_FULL_FINANCE_GST),
            Map.entry("POSITIVE_SHIPPING_COPY_BILLING", POSITIVE_UI_AND_BUSINESS_MANDATORY),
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
    private final Function<SubLedgerLiveDbRefs, MergedSalesChannelData> templateLoader;
    private final Supplier<BiPredicate<MergedSalesChannelData, ChannelAdd>> behaviorSupplier;

    ChannelScenarioType(
            Kind kind,
            Coverage coverage,
            Set<String> tabs,
            String description,
            Function<SubLedgerLiveDbRefs, MergedSalesChannelData> templateLoader,
            Supplier<BiPredicate<MergedSalesChannelData, ChannelAdd>> behaviorSupplier) {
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

    public static ChannelScenarioType fromNameOrAlias(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String key = raw.trim().toUpperCase();
        ChannelScenarioType alias = LEGACY_ALIASES.get(key);
        if (alias != null) return alias;
        return ChannelScenarioType.valueOf(key);
    }

    @Override
    public MergedSalesChannelData loadData(SubLedgerLiveDbRefs refs) {
        MergedSalesChannelData data = templateLoader.apply(refs);
        if (data != null) {
            data.setScenarioType(this);
        }
        return data;
    }

    @Override
    public boolean execute(MergedSalesChannelData data, ChannelAdd page) {
        return behaviorSupplier.get().test(data, page);
    }
}
