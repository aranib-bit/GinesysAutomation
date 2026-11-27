package com.gsl.pages.enums.master;

import com.gsl.utils.Selenium.field.FixedOption;

import java.util.Arrays;
import java.util.Optional;

/**
 * Fixed dropdown contract for Procurement -> Price Settings -> "Populate Item Basic Price".
 */
public enum PopulateBasicPriceOption implements FixedOption {

    FROM_PRICE_CHART       ("From Price Chart", "P", false),
    AS_PER_BELOW_DEFINITION("As per below definition", "D", true);

    private final String label;
    private final String dbCode;
    private final boolean uiDefault;

    PopulateBasicPriceOption(String label, String dbCode, boolean uiDefault) {
        this.label = label;
        this.dbCode = dbCode;
        this.uiDefault = uiDefault;
    }

    @Override public String label() { return label; }
    @Override public String dbCode() { return dbCode; }
    @Override public boolean isUiDefault() { return uiDefault; }

    public boolean enablesCalculationDefinition() {
        return this == AS_PER_BELOW_DEFINITION;
    }

    public static Optional<PopulateBasicPriceOption> fromDbCode(String code) {
        if (code == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.dbCode.equalsIgnoreCase(code.trim())).findFirst();
    }

    public static Optional<PopulateBasicPriceOption> fromLabel(String text) {
        if (text == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.label.equalsIgnoreCase(text.trim())).findFirst();
    }
}
