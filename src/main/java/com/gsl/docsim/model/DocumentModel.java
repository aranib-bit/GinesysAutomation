package com.gsl.docsim.model;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * The business content of a supporting document, independent of how it is drawn (PDF, image, DOCX all render the same model). Classes are Lombok
 * value types so the template engine reads them as plain beans.
 */
@Value
@Builder(toBuilder = true)
public class DocumentModel {
    AttachmentType type;
    String title;
    String documentNumber;
    LocalDate documentDate;
    LocalDate dueDate;
    String currencySymbol;
    Party issuer;
    Party recipient;
    BankDetails bank;
    List<LineItem> items;
    BigDecimal taxableAmount;
    BigDecimal cgst;
    BigDecimal sgst;
    BigDecimal igst;
    BigDecimal gstRate;
    BigDecimal total;
    String amountInWords;
    PaymentInfo payment;
    String remarks;
    /** What a QR code on the document encodes (e.g. an invoice summary or a UPI payment string). */
    String qrPayload;
    /** Type-specific facts (vehicle no, nights stayed, litres ...), generated and seeded; templates read them by name. */
    java.util.Map<String, String> extra;
    /** Bank statement rows. */
    List<Txn> transactions;

    @Value
    @Builder
    public static class Txn {
        LocalDate date;
        String narration;
        String reference;
        BigDecimal debit;
        BigDecimal credit;
        BigDecimal balance;
    }

    @Value
    @Builder
    public static class Party {
        String name;
        String gstin;
        String pan;
        String address;
        String city;
        String state;
        String pin;
        String phone;
        String email;
    }

    @Value
    @Builder
    public static class BankDetails {
        String bankName;
        String branch;
        String accountNo;
        String ifsc;
    }

    @Value
    @Builder
    public static class LineItem {
        int serial;
        String description;
        String hsn;
        int quantity;
        BigDecimal rate;
        BigDecimal amount;
    }

    @Value
    @Builder
    public static class PaymentInfo {
        String mode;
        /** UTR / UPI reference / transaction id. */
        String reference;
        LocalDate date;
        String instrumentNo;
        String instrumentDate;
        String status;
    }
}
