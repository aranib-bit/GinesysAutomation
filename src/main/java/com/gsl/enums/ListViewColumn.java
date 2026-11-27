package com.gsl.enums;

/**
 * Which list-view DTO property (= {@code NRV_VOUCHER_*_LIST} column) each grid column of a Finance list screen
 * is compared against. Lives in code, not in an editable file, so a mapping can only change through a reviewed
 * code change. Verified against the live views on staging (2026-11-04).
 *
 * <p>{@code columnName} is the grid column enum constant's name (e.g. {@code VOUCHER_NO}). A column with no
 * constant here is simply not validated.
 */
public enum ListViewColumn {

    // General Voucher (NRV_VOUCHER_GENERAL_LIST)
    GV_VOUCHER_NO(FinListScreen.GV, "VOUCHER_NO", "VoucherNumber"),
    GV_VOUCHER_DATE(FinListScreen.GV, "VOUCHER_DATE", "VoucherDate"),
    GV_OWNER_SITE(FinListScreen.GV, "OWNER_SITE", "OwnerSite"),
    GV_OWNER_SITE_SHORT_NAME(FinListScreen.GV, "OWNER_SITE_SHORT_NAME", "OwnerSiteShortName"),
    GV_CASH_BANK_NAME(FinListScreen.GV, "CASH_BANK_NAME", "CashBankName"),
    GV_REFERENCE(FinListScreen.GV, "REFERENCE", "Reference"),
    GV_REMARKS(FinListScreen.GV, "REMARKS", "Remarks"),
    GV_RELEASE_STATUS(FinListScreen.GV, "RELEASE_STATUS", "StatusDisplay"),
    GV_PAYMENT_MODE(FinListScreen.GV, "PAYMENT_MODE", "PaymentMode"),
    GV_INSTRUMENT_NO(FinListScreen.GV, "INSTRUMENT_NO", "InstrumentNumber"),
    GV_INSTRUMENT_DATE(FinListScreen.GV, "INSTRUMENT_DATE", "InstrumentDate"),
    GV_CHEQUE_LABEL(FinListScreen.GV, "CHEQUE_LABEL", "ChequeLabel"),
    GV_RELEASED_ON(FinListScreen.GV, "RELEASED_ON", "ReleasedOn"),
    GV_RELEASED_BY(FinListScreen.GV, "RELEASED_BY", "ReleasedBy"),
    GV_CREATED_ON(FinListScreen.GV, "CREATED_ON", "CreatedOn"),
    GV_CREATED_BY(FinListScreen.GV, "CREATED_BY", "CreatedBy"),
    GV_LAST_MODIFIED_ON(FinListScreen.GV, "LAST_MODIFIED_ON", "LastModifiedOn"),
    GV_LAST_MODIFIED_BY(FinListScreen.GV, "LAST_MODIFIED_BY", "LastModifiedBy"),
    GV_YEAR_NAME(FinListScreen.GV, "YEAR_NAME", "YearName"),
    GV_NO_OF_ATTACHMENTS(FinListScreen.GV, "NO_OF_ATTACHMENTS", "NoOfAttachments"),
    GV_ENTRY_SOURCE(FinListScreen.GV, "ENTRY_SOURCE", "EntrySource"),
    GV_PAYMENT_AMT_CR(FinListScreen.GV, "PAYMENT_AMT_CR", "PaymentAmtCr"),
    GV_RECEIPT_AMT_DR(FinListScreen.GV, "RECEIPT_AMT_DR", "ReceiptAmtDr"),
    // AP Voucher (NRV_VOUCHER_AP_LIST)
    AP_VOUCHER_NO(FinListScreen.AP, "VOUCHER_NO", "VoucherNumber"),
    AP_VOUCHER_DATE(FinListScreen.AP, "VOUCHER_DATE", "VoucherDate"),
    AP_OWNER_SITE(FinListScreen.AP, "OWNER_SITE", "OwnerSite"),
    AP_OWNER_SITE_SHORT_NAME(FinListScreen.AP, "OWNER_SITE_SHORT_NAME", "OwnerSiteShortName"),
    AP_CASH_BANK_NAME(FinListScreen.AP, "CASH_BANK_NAME", "CashBankName"),
    // AP.REFERENCE not validated: the AP grid has TWO columns headed "Reference" (reference, refno) and the header text cannot tell them apart.
    // AP.REFERENCE=Reference
    AP_REMARKS(FinListScreen.AP, "REMARKS", "Remarks"),
    AP_RELEASE_STATUS(FinListScreen.AP, "RELEASE_STATUS", "StatusDisplay"),
    AP_PAYMENT_MODE(FinListScreen.AP, "PAYMENT_MODE", "PaymentMode"),
    AP_INSTRUMENT_NO(FinListScreen.AP, "INSTRUMENT_NO", "ChqNo"),
    AP_INSTRUMENT_DATE(FinListScreen.AP, "INSTRUMENT_DATE", "ChqDt"),
    AP_CHEQUE_LABEL(FinListScreen.AP, "CHEQUE_LABEL", "ChqLabel"),
    AP_RELEASED_ON(FinListScreen.AP, "RELEASED_ON", "ReleasedOn"),
    AP_RELEASED_BY(FinListScreen.AP, "RELEASED_BY", "ReleasedBy"),
    AP_CREATED_ON(FinListScreen.AP, "CREATED_ON", "CreatedOn"),
    AP_CREATED_BY(FinListScreen.AP, "CREATED_BY", "CreatedBy"),
    AP_LAST_MODIFIED_ON(FinListScreen.AP, "LAST_MODIFIED_ON", "LastModifiedOn"),
    AP_LAST_MODIFIED_BY(FinListScreen.AP, "LAST_MODIFIED_BY", "LastModifiedBy"),
    AP_YEAR_NAME(FinListScreen.AP, "YEAR_NAME", "YearName"),
    AP_NO_OF_ATTACHMENTS(FinListScreen.AP, "NO_OF_ATTACHMENTS", "NoOfAttachments"),
    AP_ENTRY_SOURCE(FinListScreen.AP, "ENTRY_SOURCE", "EntrySource"),
    AP_PAYMENT_AMT_CR(FinListScreen.AP, "PAYMENT_AMT_CR", "PaymentAmtCr"),
    AP_ON_ACCOUNT(FinListScreen.AP, "ON_ACCOUNT", "OnAccountDisplay"),
    AP_SLID(FinListScreen.AP, "SLID", "SLID"),
    AP_SL_NAME(FinListScreen.AP, "SL_NAME", "SubLedgerName"),
    AP_BRS_DATE(FinListScreen.AP, "BRS_DATE", "BrsDt"),
    // AR Voucher (NRV_VOUCHER_AR_LIST)
    AR_VOUCHER_NO(FinListScreen.AR, "VOUCHER_NO", "VoucherNumber"),
    AR_VOUCHER_DATE(FinListScreen.AR, "VOUCHER_DATE", "VoucherDate"),
    AR_OWNER_SITE(FinListScreen.AR, "OWNER_SITE", "OwnerSite"),
    AR_OWNER_SITE_SHORT_NAME(FinListScreen.AR, "OWNER_SITE_SHORT_NAME", "OwnerSiteShortName"),
    AR_CASH_BANK_NAME(FinListScreen.AR, "CASH_BANK_NAME", "CashBankName"),
    // AR.REFERENCE not validated: same duplicate "Reference" header text (reference, refno).
    // AR.REFERENCE=Reference
    AR_REMARKS(FinListScreen.AR, "REMARKS", "Remarks"),
    AR_RELEASE_STATUS(FinListScreen.AR, "RELEASE_STATUS", "StatusDisplay"),
    AR_PAYMENT_MODE(FinListScreen.AR, "PAYMENT_MODE", "PaymentMode"),
    AR_INSTRUMENT_NO(FinListScreen.AR, "INSTRUMENT_NO", "ChqNo"),
    AR_INSTRUMENT_DATE(FinListScreen.AR, "INSTRUMENT_DATE", "ChqDt"),
    AR_CHEQUE_LABEL(FinListScreen.AR, "CHEQUE_LABEL", "ChqLabel"),
    AR_RELEASED_ON(FinListScreen.AR, "RELEASED_ON", "ReleasedOn"),
    AR_RELEASED_BY(FinListScreen.AR, "RELEASED_BY", "ReleasedBy"),
    AR_CREATED_ON(FinListScreen.AR, "CREATED_ON", "CreatedOn"),
    AR_CREATED_BY(FinListScreen.AR, "CREATED_BY", "CreatedBy"),
    AR_LAST_MODIFIED_ON(FinListScreen.AR, "LAST_MODIFIED_ON", "LastModifiedOn"),
    AR_LAST_MODIFIED_BY(FinListScreen.AR, "LAST_MODIFIED_BY", "LastModifiedBy"),
    AR_YEAR_NAME(FinListScreen.AR, "YEAR_NAME", "YearName"),
    AR_NO_OF_ATTACHMENTS(FinListScreen.AR, "NO_OF_ATTACHMENTS", "NoOfAttachments"),
    AR_ENTRY_SOURCE(FinListScreen.AR, "ENTRY_SOURCE", "EntrySource"),
    AR_RECEIPT_AMT_DR(FinListScreen.AR, "RECEIPT_AMT_DR", "ReceiptAmtDr"),
    AR_SLID(FinListScreen.AR, "SLID", "SLID"),
    AR_SL_NAME(FinListScreen.AR, "SL_NAME", "SubLedgerName"),
    AR_BRS_DATE(FinListScreen.AR, "BRS_DATE", "BrsDt"),
    // AP columns added for checkbox / date / number filter validation
    AP_APPROVAL_STATUS(FinListScreen.AP, "APPROVAL_STATUS", "ApprovalStatusDisplay"),
    AP_PAYMENT_METHOD(FinListScreen.AP, "PAYMENT_METHOD", "PaymentMethod"),
    AP_PAYMENT_STATUS(FinListScreen.AP, "PAYMENT_STATUS", "PaymentStatus");

    private final FinListScreen screen;
    private final String columnName;
    private final String property;

    ListViewColumn(FinListScreen screen, String columnName, String property) {
        this.screen = screen;
        this.columnName = columnName;
        this.property = property;
    }

    public FinListScreen screen() {
        return screen;
    }

    public String columnName() {
        return columnName;
    }

    /** The list DTO property / view column this grid column maps to. */
    public String property() {
        return property;
    }

    /** The property for a grid column of {@code screen}, or {@code null} when that column is not mapped (not validated). */
    public static String propertyOf(FinListScreen screen, String columnName) {
        for (ListViewColumn c : values()) {
            if (c.screen == screen && c.columnName.equals(columnName)) {
                return c.property;
            }
        }
        return null;
    }
}
