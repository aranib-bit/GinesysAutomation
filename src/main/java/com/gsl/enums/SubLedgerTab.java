package com.gsl.enums;

/**
 * Top-level tabs available across Sub-Ledger master creation/editing windows.
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 5.1.
 */
public enum SubLedgerTab {
    GENERAL("General"),
    PROCUREMENT("Procurement"),
    SALES("Sales"),
    FINANCE("Finance"),
    PRODUCTION("Production"),
    USER_DEFINED_FIELDS("User Defined Fields");

    private final String label;

    SubLedgerTab(String label) {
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
