package com.gsl.pages.enums.master;

/**
 * Column header titles within Sub-Ledger grids (General Ledger, Sites, TDS, Exceptions).
 */
public enum SubLedgerGridColumn {
    GENERAL_LEDGER_NAME("General Ledger Name"),
    EXTINCT            ("Extinct"),
    SITE_NAME          ("Site Name"),
    SITE_TYPE          ("Site Type"),
    OU_NAME            ("OU Name"),
    ORGANIZATION_UNIT  ("Organization Unit"),
    TDS_NAME           ("TDS Name"),
    SECTION            ("Section"),
    DATE_FROM          ("Date From"),
    DATE_TO            ("Date To"),
    CERTIFICATE_NO     ("Certificate No."),
    MAX_LIMIT          ("Max Limit"),
    TDS_RATE           ("TDS Rate");

    private final String header;

    SubLedgerGridColumn(String header) {
        this.header = header;
    }

    public String header() {
        return header;
    }

    public String label() {
        return header;
    }
}
