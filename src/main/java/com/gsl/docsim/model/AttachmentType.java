package com.gsl.docsim.model;

/**
 * The supporting documents ERP users upload (not documents the ERP itself generates). Each type names its HTML template under
 * {@code attachment/templates/}; a type whose template is not built yet reports {@link #hasTemplate()} = false and the resolver falls back to one that is.
 */
public enum AttachmentType {
    PURCHASE_INVOICE("Purchase Invoice", "purchase_invoice"),
    SALES_INVOICE("Sales Invoice", "sales_invoice"),
    DELIVERY_CHALLAN("Delivery Challan", "delivery_challan"),
    PACKING_LIST("Packing List", "packing_list"),
    UPI_RECEIPT("UPI Payment Receipt", "upi_receipt"),
    NEFT_RECEIPT("NEFT Transfer Advice", "neft_receipt"),
    RTGS_RECEIPT("RTGS Transfer Advice", "rtgs_receipt"),
    BANK_STATEMENT("Bank Statement", "bank_statement"),
    BANK_ADVICE("Bank Payment Advice", "bank_advice"),
    GST_CERTIFICATE("GST Registration Certificate", "gst_certificate"),
    PAN_CARD("PAN Card", "pan_card"),
    CANCELLED_CHEQUE("Cancelled Cheque", "cancelled_cheque"),
    TRANSPORT_RECEIPT("Transport Receipt", "transport_receipt"),
    COURIER_RECEIPT("Courier Receipt", "courier_receipt"),
    HOTEL_BILL("Hotel Bill", "hotel_bill"),
    PETROL_RECEIPT("Fuel Receipt", "petrol_receipt"),
    RESTAURANT_BILL("Restaurant Bill", "restaurant_bill"),
    VENDOR_QUOTATION("Vendor Quotation", "vendor_quotation"),
    PURCHASE_ORDER("Purchase Order", "purchase_order"),
    LETTERHEAD("Letterhead", "letterhead"),
    AGREEMENT("Agreement", "agreement");

    private final String title;
    private final String templateName;

    AttachmentType(String title, String templateName) {
        this.title = title;
        this.templateName = templateName;
    }

    public String title() {
        return title;
    }

    public String templateName() {
        return templateName;
    }

    /** True when the HTML template for this type exists on the classpath. */
    public boolean hasTemplate() {
        return AttachmentType.class.getClassLoader().getResource("attachment/templates/" + templateName + ".html") != null;
    }

    public static AttachmentType parse(String text) {
        return valueOf(text.trim().toUpperCase().replace(' ', '_').replace('-', '_'));
    }
}
