package com.gsl.pages.enums.master;

import com.gsl.utils.Selenium.field.FixedOption;

import java.util.Arrays;
import java.util.Optional;

/**
 * Fixed dropdown contract for Finance -> Statutory -> "GST Category".
 */
public enum GstCategoryOption implements FixedOption {

    UNREGISTERED("Unregistered", "U", true, false),
    REGISTERED  ("Registered", "R", false, true);

    private final String label;
    private final String dbCode;
    private final boolean uiDefault;
    private final boolean gstFieldsEnabled;

    GstCategoryOption(String label, String dbCode, boolean uiDefault, boolean gstFieldsEnabled) {
        this.label = label;
        this.dbCode = dbCode;
        this.uiDefault = uiDefault;
        this.gstFieldsEnabled = gstFieldsEnabled;
    }

    @Override public String label() { return label; }
    @Override public String dbCode() { return dbCode; }
    @Override public boolean isUiDefault() { return uiDefault; }

    public boolean enablesGstFields() { return gstFieldsEnabled; }

    public static Optional<GstCategoryOption> fromDbCode(String code) {
        if (code == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.dbCode.equalsIgnoreCase(code.trim())).findFirst();
    }

    public static Optional<GstCategoryOption> fromLabel(String text) {
        if (text == null) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.label.equalsIgnoreCase(text.trim())).findFirst();
    }
}
