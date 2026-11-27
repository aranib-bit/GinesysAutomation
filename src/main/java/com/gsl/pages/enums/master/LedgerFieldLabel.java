package com.gsl.pages.enums.master;

/**
 * Typed UI labels for Finance -> Setup -> Chart of Accounts -> Ledger (Add/Edit modal).
 */
public enum LedgerFieldLabel {

    NAME("Name"),
    ABBREVIATION("Abbreviation"),
    GROUP("Group"),
    TYPE("Type"),
    NATURE("Nature"),
    SUB_LEDGER_APPLICABLE("Sub Ledger Applicable"),
    SITE_APPLICABLE("Site Applicable"),
    CHEQUE_LABEL("Cheque Label"),
    TDS_SOURCE("TDS Source"),
    CENTRAL_SALES_TAX_NO("Central Sales Tax No."),
    LOCAL_SALES_TAX_NO("Local Sales Tax No."),
    PAN("PAN"),
    INTEREST_RATE("Interest Rate"),
    CONTACT_PERSON("Contact Person"),
    ADDRESS("Address"),
    PHONE_NUMBER("Phone Number"),
    FAX_NUMBER("Fax Number"),
    EMAIL("Email"),
    WEBSITE("Website"),
    TAB_GENERAL("General"),
    TAB_APPLICABLE_SITES("Applicable Sites");

    private final String label;

    LedgerFieldLabel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
