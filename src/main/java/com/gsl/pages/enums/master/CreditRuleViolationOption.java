package com.gsl.pages.enums.master;

import com.gsl.utils.Selenium.field.FixedOption;

import java.util.Arrays;
import java.util.Optional;

/**
 * Fixed dropdown contract for Sales -> Credit Verification -> "Credit Rule violation depends on".
 * Declares which dependent credit/overdue child fields are enabled per option.
 */
public enum CreditRuleViolationOption implements FixedOption {

    NONE                    ("None", "N", true, false, false),
    CREDIT_LIMIT            ("Credit Limit", "C", false, true, false),
    OVERDUE                 ("Overdue", "O", false, false, true),
    CREDIT_LIMIT_AND_OVERDUE("Credit Limit & Overdue", "B", false, true, true);

    private final String label;
    private final String dbCode;
    private final boolean uiDefault;
    private final boolean creditLimitEnabled;
    private final boolean overdueEnabled;

    CreditRuleViolationOption(String label, String dbCode, boolean uiDefault,
                              boolean creditLimitEnabled, boolean overdueEnabled) {
        this.label = label;
        this.dbCode = dbCode;
        this.uiDefault = uiDefault;
        this.creditLimitEnabled = creditLimitEnabled;
        this.overdueEnabled = overdueEnabled;
    }

    @Override public String label() { return label; }
    @Override public String dbCode() { return dbCode; }
    @Override public boolean isUiDefault() { return uiDefault; }

    public boolean isCreditLimitEnabled() { return creditLimitEnabled; }
    public boolean isOverdueEnabled() { return overdueEnabled; }

    public static Optional<CreditRuleViolationOption> fromDbCode(String code) {
        if (code == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.dbCode.equalsIgnoreCase(code.trim())).findFirst();
    }

    public static Optional<CreditRuleViolationOption> fromLabel(String text) {
        if (text == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.label.equalsIgnoreCase(text.trim())).findFirst();
    }
}
