package com.gsl.pages.enums.master;

/**
 * Section and panel titles within Sub-Ledger Master dialogs.
 * Used for container scoping without hardcoded text literals.
 */
public enum SubLedgerSectionTitle {
    ALLOW_TRANSACT_WITH_LEDGERS("Allow to Transact with these Ledgers"),
    APPLICABLE_SITES           ("Applicable Sites"),
    TDS_INFORMATION            ("TDS Information"),
    EXCEPTION_DETAILS          ("Exception Details"),
    REGISTRATION_NUMBERS       ("Registration Numbers"),
    BANK_DETAILS               ("Bank Details"),
    PURCHASE_LEDGERS           ("Purchase Ledgers"),
    BILLING_DETAILS            ("Billing Details"),
    SHIPPING_DETAILS           ("Shipping Details"),
    ITEM_SETTINGS              ("Item Settings"),
    PRICE_SETTINGS             ("Price Settings"),
    ORDER_SETTINGS             ("Order Settings"),
    PAYMENT_SETTINGS           ("Payment Settings"),
    DOCUMENT_SETTINGS          ("Document Settings"),
    INCOMING_LOGISTICS         ("Incoming Logistics");

    private final String label;

    SubLedgerSectionTitle(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
