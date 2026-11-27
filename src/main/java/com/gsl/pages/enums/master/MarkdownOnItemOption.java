package com.gsl.pages.enums.master;

import com.gsl.utils.Selenium.field.FixedOption;

import java.util.Arrays;
import java.util.Optional;

/**
 * Fixed dropdown contract for Procurement -> Price Settings -> "Markdown on Item"
 * (exact on-screen order verified from screenshot).
 */
public enum MarkdownOnItemOption implements FixedOption {

    BASIC_RATE    ("Basic Rate (Last Purchase)", "B", false),
    EFFECTIVE_RATE("Effective Rate (Last Landing Cost)", "E", false),
    STANDARD_RATE ("Standard Rate (User Defined)", "S", false),
    WSP           ("WSP (Wholesale Price)", "W", false),
    RSP           ("RSP (Retail Sale Price)", "R", true),
    MRP           ("MRP (Maximum Retail Price)", "M", false);

    private final String label;
    private final String dbCode;
    private final boolean uiDefault;

    MarkdownOnItemOption(String label, String dbCode, boolean uiDefault) {
        this.label = label;
        this.dbCode = dbCode;
        this.uiDefault = uiDefault;
    }

    @Override public String label() { return label; }
    @Override public String dbCode() { return dbCode; }
    @Override public boolean isUiDefault() { return uiDefault; }

    public static Optional<MarkdownOnItemOption> fromDbCode(String code) {
        if (code == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.dbCode.equalsIgnoreCase(code.trim())).findFirst();
    }

    public static Optional<MarkdownOnItemOption> fromLabel(String text) {
        if (text == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.label.equalsIgnoreCase(text.trim())).findFirst();
    }
}
