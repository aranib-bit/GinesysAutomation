package com.gsl.pages.enums.master;

import java.util.Arrays;

/**
 * Fixed dropdown options for "Nature:*" on Finance -> Setup -> Chart of Accounts -> Ledger.
 */
public enum LedgerNatureOption {

    GENERAL("General", "G", true),
    CASH("Cash", "C", false),
    BANK("Bank", "B", false),
    AR_AP("Ar/Ap", "R", false);

    private final String label;
    private final String dbCode;
    private final boolean uiDefault;

    LedgerNatureOption(String label, String dbCode, boolean uiDefault) {
        this.label = label;
        this.dbCode = dbCode;
        this.uiDefault = uiDefault;
    }

    public String label() { return label; }
    public String dbCode() { return dbCode; }
    public boolean isDefault() { return uiDefault; }

    public static LedgerNatureOption fromDbCode(String code) {
        if (code == null) return null;
        String trimmed = code.trim();
        return Arrays.stream(values())
                .filter(v -> v.dbCode.equalsIgnoreCase(trimmed) || v.label.equalsIgnoreCase(trimmed))
                .findFirst()
                .orElse(null);
    }
}
