package com.gsl.flow.Finance.Operations.Common;

import com.gsl.docsim.model.AttachmentSubject;
import com.gsl.docsim.model.AttachmentType;
import com.gsl.enums.PaymentSelectionType;
import com.gsl.enums.VoucherDomain;
import com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherDocumentHeader;
import com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherPaymentInfo;
import com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherSubLedgerRow;
import com.gsl.testdata.dto.VoucherReportData;

import com.gsl.model.finance.FinSl;

import java.util.List;
import java.util.Map;

/**
 * Domain bridge (Finance vouchers): turns the voucher under test into the generic {@link AttachmentSubject} and picks the document type, so the
 * engine ({@code com.gsl.docsim}) never learns what a voucher is. Anything the data does not carry (amount, GSTIN, bank details) is generated.
 */
public final class FinanceAttachmentSubjectFactory {

    private FinanceAttachmentSubjectFactory() {}

    public static AttachmentSubject from(VoucherDomain domain, VoucherReportData data) {
        if (data == null) return AttachmentSubject.empty();
        VoucherDocumentHeader h = data.getDocumentInformation();
        List<? extends VoucherSubLedgerRow> rows = data.getSubLedgerInformationList();
        List<? extends VoucherPaymentInfo> pays = data.getPaymentInformationList();
        VoucherSubLedgerRow row = rows == null || rows.isEmpty() ? null : rows.get(0);
        VoucherPaymentInfo pay = pays == null || pays.isEmpty() ? null : pays.get(0);
        return new AttachmentSubject(domain.name(), row == null ? null : row.getSubLedger(), row == null ? null : row.getId(), null,
                h == null ? null : h.getDocumentdate(), h == null ? null : h.getReference(), h == null ? null : h.getRemarks(),
                pay == null || pay.getPaymentMode() == null ? null : pay.getPaymentMode().name(), pay == null ? null : pay.getInstrumentNo(),
                pay == null ? null : pay.getInstrumentDate(), pay == null ? null : pay.getDrawnOn(), h == null ? null : h.getOwnersite(),
                null, null, null, null, null, null, null);
    }

    /**
     * Which type the data wants, most specific first: the row's own {@code getAttachmentDocType()}, then the per-scenario map
     * ({@code attachment.doctype.scenario}), then the per-page and global settings. Returns {@code ""} when nothing is configured (the
     * payment-mode default then applies in {@link #resolveType}).
     */
    public static String configuredType(VoucherReportData data, String scenarioMap, String page, String global) {
        if (data != null && data.getAttachmentDocType() != null && !data.getAttachmentDocType().isBlank()) return data.getAttachmentDocType().trim();
        String label = data == null ? null : data.getScenarioTypeLabel();
        if (label != null && scenarioMap != null && !scenarioMap.isBlank()) {
            for (String pair : scenarioMap.split(";")) {
                int eq = pair.indexOf('=');
                if (eq > 0 && pair.substring(0, eq).trim().equalsIgnoreCase(label.trim())) return pair.substring(eq + 1).trim();
            }
        }
        if (page != null && !page.isBlank()) return page.trim();
        return global == null ? "" : global.trim();
    }

    /** Fills what the sub-ledger MASTER knows (GSTIN, PAN, address, bank) so the document describes the real party; blank or missing master values
     *  stay null and the engine generates valid ones. */
    public static AttachmentSubject withMaster(AttachmentSubject s, FinSl m) {
        if (m == null) return s;
        return new AttachmentSubject(s.page(), s.partyName(), s.partyId(), s.amount(), s.date(), s.reference(), s.narration(), s.paymentMode(),
                s.instrumentNo(), s.instrumentDate(), blankToNull(m.getBankname()) != null ? m.getBankname() : s.bankName(), s.ownerSite(),
                blankToNull(m.getCpGstinNo()), blankToNull(m.getPan()), blankToNull(m.getBaddr()), blankToNull(m.getBcity()),
                blankToNull(m.getBpin()), blankToNull(m.getBankaccountno()), blankToNull(m.getBankifccode()));
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    /** The configured type for the page ({@code attachment.doctype.<page>}, then {@code attachment.doctype}), else by payment mode. */
    public static AttachmentType resolveType(String configured, AttachmentSubject subject) {
        return resolveType(configured, subject, AttachmentType::hasTemplate);
    }

    /** As above, falling back to the purchase invoice when the chosen type is not {@code available} in the output format. */
    public static AttachmentType resolveType(String configured, AttachmentSubject subject, java.util.function.Predicate<AttachmentType> available) {
        AttachmentType type = null;
        if (configured != null && !configured.isBlank() && !"AUTO".equalsIgnoreCase(configured.trim())) {
            type = AttachmentType.parse(configured);
        } else if (subject.paymentMode() != null) {
            type = switch (PaymentSelectionType.valueOf(subject.paymentMode())) {
                case NEFT_RTGS -> AttachmentType.NEFT_RECEIPT;
                case CHEQUE -> AttachmentType.CANCELLED_CHEQUE;
                case CASH -> AttachmentType.PURCHASE_INVOICE;
            };
        }
        if (type == null) type = AttachmentType.PURCHASE_INVOICE;
        return available.test(type) ? type : AttachmentType.PURCHASE_INVOICE;
    }
}
