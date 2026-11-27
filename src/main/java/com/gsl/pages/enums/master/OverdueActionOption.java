package com.gsl.pages.enums.master;

import com.gsl.utils.Selenium.field.FixedOption;

import java.util.Arrays;
import java.util.Optional;

/**
 * Fixed dropdown contract for Production -> Manufacturing Settings -> "Overdue Action".
 */
public enum OverdueActionOption implements FixedOption {

    NO_RESTRICTION("No Restriction", "N", true),
    WARN          ("Warn", "W", false),
    STOP          ("Stop", "S", false);

    private final String label;
    private final String dbCode;
    private final boolean uiDefault;

    OverdueActionOption(String label, String dbCode, boolean uiDefault) {
        this.label = label;
        this.dbCode = dbCode;
        this.uiDefault = uiDefault;
    }

    @Override public String label() { return label; }
    @Override public String dbCode() { return dbCode; }
    @Override public boolean isUiDefault() { return uiDefault; }

    public static Optional<OverdueActionOption> fromDbCode(String code) {
        if (code == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.dbCode.equalsIgnoreCase(code.trim())).findFirst();
    }

    public static Optional<OverdueActionOption> fromLabel(String text) {
        if (text == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.label.equalsIgnoreCase(text.trim())).findFirst();
    }
}
