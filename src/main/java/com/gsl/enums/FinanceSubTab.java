package com.gsl.enums;

/**
 * Vertical sub-tabs within the Sub-Ledger Finance tab container.
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 5.1.
 */
public enum FinanceSubTab {
    STATUTORY("Statutory"),
    LEDGERS("Ledgers"),
    GENERAL_LEDGER("General Ledger"),
    TDS("TDS");

    private final String label;

    FinanceSubTab(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
