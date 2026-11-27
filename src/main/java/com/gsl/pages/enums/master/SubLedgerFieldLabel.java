package com.gsl.pages.enums.master;

/**
 * Field labels across Sub-Ledger Master screens (Vendor, Customer, Employee, Other, Channel).
 * Guarantees 100% typed enums for all field locators, avoiding hardcoded string literals.
 */
public enum SubLedgerFieldLabel {

    // ── Header / General ─────────────────────────────────────────────────────
    VENDOR_ID          ("Vendor ID"),
    CUSTOMER_ID        ("Customer ID"),
    EMPLOYEE_ID        ("Employee ID"),
    NAME               ("Name"),
    ALIAS              ("Alias"),
    COMPANY_TYPE       ("Company Type"),
    INDUSTRY_TYPE      ("Industry Type"),
    PRODUCT_TYPE       ("Product Type"),
    BRAND_NAME         ("Brand Name"),
    DIRECTOR_OWNER_NAME("Director / Owner Name"),
    CLASS_NAME         ("Class Name"),
    CLASS_TYPE         ("Class Type"),
    AR_LEDGER          ("AR Ledger"),
    TRANSPORTER_NAME   ("Transporter Name"),
    REMARKS            ("Remarks"),

    // ── Contact / Address ────────────────────────────────────────────────────
    CONTACT_PERSON     ("Contact Person"),
    ADDRESS            ("Address"),
    CITY               ("City"),
    DISTRICT           ("District"),
    PINCODE            ("Pin code"),
    PHONE_NUMBER       ("Phone Number"),
    MOBILE_NUMBER      ("Mobile"),
    OFFICE_NO_1        ("Office No"),
    OFFICE_NO_2        ("Office No. 2"),
    OFFICE_NO_3        ("Office No. 3"),
    RESIDENCE_NO       ("Residence No"),
    FAX_NO             ("Fax No"),
    EMAIL              ("Email"),
    ALTERNATIVE_EMAIL  ("Alternative email"),
    WEBSITE            ("Website"),
    SAME_AS_BILLING    ("Same as Billing"),

    // ── Procurement ──────────────────────────────────────────────────────────
    ALLOW_CASH_DISCOUNT       ("Allow Cash Discount in AP Voucher, on full payment of Purchase Invoice"),
    ENABLE_BALE_WISE_QTY      ("Enable Bale wise Quantity"),
    // Verified live 2026-11-26 (clone-stage-ideal, Vendor > Procurement > Payment Settings): the two number fields
    // appear after ticking Allow Cash Discount, rendered as "Discount [ ] % if Paid within [ ] days."
    DISCOUNT_PCT              ("Discount"),
    ALLOWED_DAYS              ("if Paid within"),
    TAX_REGION                ("Tax Region"),
    TRADE_GROUP               ("Trade Group"),
    PURCHASE_TERM             ("Purchase Term"),
    PURCHASE_FORM             ("Purchase Form"),
    DUE_DATE_BASIS_ON         ("Due Date Basis on"),
    ALLOW_CONSIGNMENT_PURCHASE("Allow Consignment Purchase"),
    LOGISTICS_APPLICABLE      ("Logistics Applicable"),
    GATE_ENTRY_APPLICABLE     ("Gate Entry Applicable"),
    PO_BOOKING_CURRENCY       ("Purchase Order Booking Currency"),
    DELIVER_ORDER_WITHIN      ("Deliver the Order within"),
    BUFFER_TIME_ALLOWED       ("Buffer Time Allowed"),
    PO_LIMIT                  ("Purchase Order Limit"),
    CREATE_ITEM_WITH_RSP_AS   ("Create Item with RSP as"),
    CREATE_ITEM_WITH_WSP_AS   ("Create Item with WSP as"),
    MARKUP_ON_STD_RATE        ("Markup on Std. Rate"),
    IN_MULTIPLES_OF           ("in Multiples of"),
    POPULATE_ITEM_BASIC_PRICE ("Populate Item Basic Price"),
    APPLY                     ("Apply"),
    MARKDOWN_ON_ITEM          ("Markdown on Item"),
    ROUND_OFF                 ("Round Off"),

    // ── Sales ────────────────────────────────────────────────────────────────
    PRICE_LIST_NAME           ("Price List Name"),
    SALES_TERM                ("Sales Term"),
    SALES_FORM                ("Sales Form"),
    AGENT_NAME                ("Agent Name"),
    COMMISSION                ("Commission"),
    CREDIT_RATING             ("Credit Rating"),
    INVOICE_DUE_DATE          ("Invoice Due Date to be considered from"),
    INTEREST_CHARGED          ("Interest Charged for delayed payment"),
    CREDIT_RULE_VIOLATION     ("Credit Rule violation depends on"),
    INVOICE_CREDIT_LIMIT      ("Invoice Credit Limit set to Rs"),
    TOLERANCE                 ("with Tolerance of"),
    OVERDUE_DAYS              ("No. of days for Overdue Date"),
    OVERDUE_AMOUNT            ("Overdue Amount"),
    CREDIT_LIMIT              ("Credit Limit"),
    CREDIT_DAYS               ("Credit Days"),
    CREDIT_LIMIT_EXCEED       ("Credit Limit Exceed"),
    CREDIT_DAYS_EXCEED        ("Credit Days Exceed"),

    // ── Production & Channel ─────────────────────────────────────────────────
    ALLOW_JOBBER_STOCKPOINT   ("Allow Jobber Stockpoint"),
    ALLOW_MFG_UNIT_STOCKPOINT ("Allow Manufacturing Unit Stock Point Selection"),
    MAX_DAYS                  ("Max Days"),
    MAX_OVERDUE_DAYS          ("Maximum Overdue Days"),
    OVERDUE_ACTION            ("Overdue Action"),
    MODE_OF_OPERATIONS        ("Mode of Operations"),
    MARKETPLACE_CHANNEL_CODE  ("Marketplace Channel Code"),
    IS_MARKETPLACE            ("Is Marketplace"),

    // ── Finance: Statutory ───────────────────────────────────────────────────
    PAN_AVAILABLE        ("PAN Available"),
    PAN_NO               ("PAN No"),
    CIN_NO               ("CIN No"),
    GST_CATEGORY         ("GST Category"),
    GST_IDENTIFICATION_NO("GST Identification No"),
    GST_STATE            ("GST State"),
    TAXPAYER_TYPE        ("Taxpayer type"),
    GSTIN_STATUS         ("GSTIN Status"),
    GSTIN_VERIFIED_ON    ("Verified On"),
    TRANSPORTER_ID       ("Transporter ID"),
    VAT_NO               ("VAT No"),
    CST_NO               ("CST No"),
    EXCISE_NO            ("Excise No"),
    SERVICE_TAX_NO       ("Service Tax No"),
    SERVICE_TAX_CATEGORY ("Service Tax Category"),
    SSI_NO               ("SSI No"),
    MICRO_SMALL_ESTD_NO  ("Micro & Small Estd. No"),
    DATED                ("Dated"),

    // ── Finance: Bank ────────────────────────────────────────────────────────
    BANK_NAME   ("Bank Name"),
    ACCOUNT_NO  ("Account No."),
    MICR_CODE   ("MICR Code"),
    IFSC_CODE   ("IFSC Code"),
    RTGS_CODE   ("RTGS Code"),
    CHEQUE_LABEL("Cheque Label"),

    // ── Finance: Ledgers ─────────────────────────────────────────────────────
    PURCHASE_LEDGER       ("Purchase Ledger"),
    PURCHASE_RETURN_LEDGER("Purchase Return Ledger"),

    // ── Finance: TDS ─────────────────────────────────────────────────────────
    TDS_APPLICABLE    ("TDS Applicable"),
    SPECIFY_TDS_SOURCE("Specify TDS Source");

    private final String label;

    SubLedgerFieldLabel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
