package com.gsl.utils.Selenium.field;

/**
 * Contract interface implemented by contract enums representing fixed dropdown lists.
 * Provides the on-screen display label, the database short code, and whether this option
 * is pre-selected as the UI default on empty forms.
 *
 * <p>Reference: {@code docs/ui/CENTRAL_FIELD_UTILITY_PLAN.md} and
 * {@code docs/ui/DROPDOWN_OPTION_CONTRACT_GUIDE.md}.
 */
public interface FixedOption {

    /**
     * Exact on-screen display label as rendered in the application UI boundlist.
     */
    String label();

    /**
     * Stored database short code (e.g. "C" for Company, "P" for Party).
     */
    String dbCode();

    /**
     * Whether this option is the pre-selected UI default on a blank/unmodified form.
     */
    default boolean isUiDefault() {
        return false;
    }
}
