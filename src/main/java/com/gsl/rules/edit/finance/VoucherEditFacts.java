package com.gsl.rules.edit.finance;

import com.gsl.enums.CashBankType;
import com.gsl.enums.VoucherDomain;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;

/**
 * Everything the Finance voucher edit rules need to know about ONE voucher, read once (see {@link VoucherEditFactsReader}). Immutable so a
 * rule can never change the answer another rule sees.
 */
@Value
@Builder(toBuilder = true)
public class VoucherEditFacts {
    VoucherDomain domain;
    long vchcode;
    /** finvchmain.release_status ('U' unposted, 'P' posted, ...). */
    String releaseStatus;
    LocalDate voucherDate;
    /** The voucher's Cash/Bank GL type (fingl.srctype). */
    CashBankType cashBank;
    /** Any finvchdet line carries a bank-reconciliation date. */
    boolean brsDone;
    /** The Cash/Bank GL has bank integration active on the voucher date (fingl.bank_intg_*). */
    boolean bankIntegrated;
    /** Latest instrument (cheque / NEFT / RTGS) date on the voucher's lines; null when it has none. */
    LocalDate instrumentDate;
    /** The voucher's own accounting year and finance month are both open. */
    boolean periodOpen;
    LocalDate yearFirstDay;
    LocalDate yearLastDay;
    LocalDate today;
    /** Role/profile permission to enter post-dated vouchers; null = not modelled yet (treated as unrestricted). */
    Boolean pdcAllowed;

    public boolean isPosted() {
        return "P".equalsIgnoreCase(releaseStatus);
    }

    public boolean isCash() {
        return cashBank == CashBankType.CASH;
    }
}
