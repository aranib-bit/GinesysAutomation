package com.gsl.pages.enums.master;

import com.gsl.enums.SubLedgerDomain;

import java.util.Set;

/**
 * Contract interface for section field enums per {@code PAGE_COMPONENT_OBJECT_GUIDE.md} section 5.2.
 * Declares each field's label, control type, and which {@link SubLedgerDomain}s it applies to
 * (empty set means common across all Sub-Ledger domains).
 */
public interface FormField {

    enum ControlType {
        TEXT,
        MEMO,
        COMBO,
        FIXED_COMBO,
        CHECKBOX,
        RADIO,
        DATE,
        SPINNER,
        READONLY_TEXT
    }

    String label();

    ControlType type();

    default Set<SubLedgerDomain> domains() {
        return Set.of();
    }

    default boolean appliesTo(SubLedgerDomain domain) {
        return domains() == null || domains().isEmpty() || domains().contains(domain);
    }
}
