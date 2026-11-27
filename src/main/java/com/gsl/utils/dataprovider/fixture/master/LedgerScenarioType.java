package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.flow.master.LedgerSaveFlowSteps;
import com.gsl.pages.Finance.Setup.LedgerAdd;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Scenario constants for Finance -> Ledger master creation tests.
 * Follows {@code <KIND>_<COVERAGE>_<SUBJECT>} naming with {@link ScenarioMeta}.
 */
public enum LedgerScenarioType implements ScenarioMeta {

    POSITIVE_UI_AND_BUSINESS_MANDATORY(
            Kind.POSITIVE, Coverage.UI_AND_BUSINESS_MANDATORY,
            Set.of("General"),
            "Ledger is created with all UI and business mandatory fields",
            LedgerTemplateLoader::positiveMandatoryOnly,
            LedgerSaveFlowSteps::executePositiveCreate
    ),

    POSITIVE_ALL_FIELDS(
            Kind.POSITIVE, Coverage.ALL_FIELDS,
            Set.of("General", "Applicable Sites"),
            "Ledger is created with all General, Others, Communication, and Applicable Sites fields",
            LedgerTemplateLoader::positiveAllFields,
            LedgerSaveFlowSteps::executePositiveCreate
    ),

    NEGATIVE_UI_MANDATORY_BLANK_NAME(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Ledger creation fails validation when Name is blank",
            LedgerTemplateLoader::negBlankName,
            LedgerSaveFlowSteps::executeNegativeCreate
    ),

    NEGATIVE_UI_MANDATORY_BLANK_ABBREVIATION(
            Kind.NEGATIVE, Coverage.UI_MANDATORY,
            Set.of("General"),
            "Ledger creation fails validation when Abbreviation is blank",
            LedgerTemplateLoader::negBlankAbbreviation,
            LedgerSaveFlowSteps::executeNegativeCreate
    ),

    BOUNDARY_ALL_FIELDS_MAX_LEN_NAME(
            Kind.BOUNDARY, Coverage.ALL_FIELDS,
            Set.of("General"),
            "Ledger handles maximum length Name",
            LedgerTemplateLoader::boundMaxLenName,
            LedgerSaveFlowSteps::executePositiveCreate
    );

    private final Kind kind;
    private final Coverage coverage;
    private final Set<String> tabs;
    private final String description;
    private final Function<LedgerLiveDbRefs, MergedFinanceLedgerData> templateLoader;
    private final BiConsumer<MergedFinanceLedgerData, LedgerAdd> behavior;

    LedgerScenarioType(
            Kind kind,
            Coverage coverage,
            Set<String> tabs,
            String description,
            Function<LedgerLiveDbRefs, MergedFinanceLedgerData> templateLoader,
            BiConsumer<MergedFinanceLedgerData, LedgerAdd> behavior) {
        this.kind = kind;
        this.coverage = coverage;
        this.tabs = tabs;
        this.description = description;
        this.templateLoader = templateLoader;
        this.behavior = behavior;
    }

    @Override public Kind kind() { return kind; }
    @Override public Coverage coverage() { return coverage; }
    @Override public Set<String> tabs() { return tabs; }
    @Override public String description() { return description; }

    public MergedFinanceLedgerData loadData(LedgerLiveDbRefs refs) {
        MergedFinanceLedgerData data = templateLoader.apply(refs);
        if (data != null) {
            data.setScenarioType(this);
        }
        return data;
    }

    public void execute(MergedFinanceLedgerData data, LedgerAdd page) {
        behavior.accept(data, page);
    }
}
