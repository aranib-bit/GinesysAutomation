package com.gsl.docsim.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * What the document under test tells the engine (all optional): the party it concerns, the amount, date and reference of the voucher, the payment
 * instrument, the bank, and master-data details when known. A missing value is filled with a valid generated one, never left blank. The engine never
 * sees a voucher type: a domain bridge (e.g. {@code FinanceAttachmentSubjectFactory}) builds this record. Carried through the file framework as the
 * string map {@link #toParameters()} ({@code FileSpec.contentParameters}).
 */
public record AttachmentSubject(String page, String partyName, String partyId, BigDecimal amount, LocalDate date, String reference,
                                String narration, String paymentMode, String instrumentNo, String instrumentDate, String bankName,
                                String ownerSite, String gstin, String pan, String address, String city, String pin, String bankAccount,
                                String ifsc) {

    public static AttachmentSubject empty() {
        return new AttachmentSubject(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null);
    }

    public Map<String, String> toParameters() {
        Map<String, String> m = new HashMap<>();
        put(m, "subject.page", page);
        put(m, "subject.partyName", partyName);
        put(m, "subject.partyId", partyId);
        put(m, "subject.amount", amount == null ? null : amount.toPlainString());
        put(m, "subject.date", date == null ? null : date.toString());
        put(m, "subject.reference", reference);
        put(m, "subject.narration", narration);
        put(m, "subject.paymentMode", paymentMode);
        put(m, "subject.instrumentNo", instrumentNo);
        put(m, "subject.instrumentDate", instrumentDate);
        put(m, "subject.bankName", bankName);
        put(m, "subject.ownerSite", ownerSite);
        put(m, "subject.gstin", gstin);
        put(m, "subject.pan", pan);
        put(m, "subject.address", address);
        put(m, "subject.city", city);
        put(m, "subject.pin", pin);
        put(m, "subject.bankAccount", bankAccount);
        put(m, "subject.ifsc", ifsc);
        return m;
    }

    public static AttachmentSubject fromParameters(Map<String, String> p) {
        String amount = p.get("subject.amount");
        String date = p.get("subject.date");
        return new AttachmentSubject(p.get("subject.page"), p.get("subject.partyName"), p.get("subject.partyId"),
                amount == null || amount.isBlank() ? null : new BigDecimal(amount),
                date == null || date.isBlank() ? null : LocalDate.parse(date), p.get("subject.reference"), p.get("subject.narration"),
                p.get("subject.paymentMode"), p.get("subject.instrumentNo"), p.get("subject.instrumentDate"), p.get("subject.bankName"),
                p.get("subject.ownerSite"), p.get("subject.gstin"), p.get("subject.pan"), p.get("subject.address"), p.get("subject.city"),
                p.get("subject.pin"), p.get("subject.bankAccount"), p.get("subject.ifsc"));
    }

    private static void put(Map<String, String> m, String key, String value) {
        if (value != null && !value.isBlank()) m.put(key, value);
    }
}
