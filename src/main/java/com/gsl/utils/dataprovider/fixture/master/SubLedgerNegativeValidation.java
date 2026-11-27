package com.gsl.utils.dataprovider.fixture.master;

/**
 * Catalogue of expected UI validation error messages for Sub-Ledger / Vendor Master negative test scenarios.
 * Follows the Finance voucher standard {@link com.gsl.utils.dataprovider.fixture.finance.NegativeValidation}
 * and {@code docs/ui/ENUM_AND_LABEL_STANDARDS.md} ("Expected UI messages").
 *
 * <p>Each constant holds the exact expected error message text (or exact core phrase after the line number prefix)
 * rendered by Ginesys Web on failed save attempts (VR-17).
 */
public enum SubLedgerNegativeValidation {

    /** Saving with blank Sub-Ledger / Vendor ID. Observed live: "1. <b>Vendor ID</b>: This field is required." */
    BLANK_ID("Vendor ID: This field is required.", "Vendor ID"),

    /** Saving with blank Name. */
    BLANK_NAME("Name: This field is required.", "Vendor Name", "Sub Ledger Name"),

    /** Saving with blank Class dropdown. */
    BLANK_CLASS("Class: This field is required.", "Account Class"),

    /** Saving with blank AR/AP control ledger. */
    BLANK_AR_AP_LEDGER("Ledger: This field is required.", "Control Ledger"),

    /** Saving with an ID that already exists in finsl.slid. */
    DUPLICATE_ID("already exists", "Duplicate"),

    /** Saving with invalid PAN or missing required PAN. Observed live: "1. <b>PAN No.</b>: This field is required." */
    INVALID_PAN("PAN No.: This field is required.", "Invalid PAN", "PAN"),

    /** Saving with invalid GSTIN format. */
    INVALID_GSTIN("Invalid GSTIN", "GSTIN"),

    /** Saving with TDS applicable but blank TDS source. */
    TDS_NO_SOURCE("TDS Source: This field is required.", "TDS Source"),

    /** Entering invalid email format. */
    INVALID_EMAIL("Invalid Email", "Email"),

    // Verified live 2026-11-26 (clone-stage-ideal): the two fields are allowBlank=true client-side, so the rule is
    // enforced SERVER-side, after all other mandatory fields pass, in an "Error: Cannot Save record: Reason: ..."
    // dialog (not the "Data validation failed" list). Observed with BOTH blank:
    //   "Discount Percentage is required to allow cash discount. Payment duration is required for eligible cash discount."
    // The single-field-blank texts below are inferred from that combined message (each sentence presumed to appear
    // alone) and are UNVERIFIED-LIVE until a one-field-blank save is observed.
    /** Allow Cash Discount on with blank Discount %. */
    NEG_CASHDISC_PCT_REQUIRED("Discount Percentage is required to allow cash discount", "Discount Percentage is required"),

    /** Allow Cash Discount on with blank "if Paid within" days. */
    NEG_CASHDISC_DAYS_REQUIRED("Payment duration is required for eligible cash discount", "Payment duration is required");

    private final String expectedMessage;
    private final String[] fallbackPhrases;

    SubLedgerNegativeValidation(String expectedMessage, String... fallbackPhrases) {
        this.expectedMessage = expectedMessage;
        this.fallbackPhrases = fallbackPhrases;
    }

    /** Returns the exact primary expected message text. */
    public String expectedMessage() {
        return expectedMessage;
    }

    /**
     * Checks if the actual message text observed in the UI matches this expected message contract.
     * Strips HTML tags, normalizes whitespace, and verifies against expectedMessage or fallback phrases (VR-17).
     */
    public boolean matches(String actualMessage) {
        if (actualMessage == null || actualMessage.isBlank()) {
            return false;
        }
        // Strip HTML tags like <b>, </b>, <br> for clean text matching
        String cleanActual = actualMessage.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim().toLowerCase();
        String cleanExpected = expectedMessage.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim().toLowerCase();

        if (cleanActual.contains(cleanExpected)) {
            return true;
        }
        if (fallbackPhrases != null) {
            for (String fallback : fallbackPhrases) {
                if (fallback != null && !fallback.isBlank()) {
                    String cleanFallback = fallback.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim().toLowerCase();
                    if (cleanActual.contains(cleanFallback)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Returns a human-readable summary of the expected message. */
    public String expectedSummary() {
        return expectedMessage;
    }
}
