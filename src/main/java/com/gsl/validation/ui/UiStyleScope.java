package com.gsl.validation.ui;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.enums.VoucherDomain;

/**
 * Thread-local "which form am I validating" for the style baseline. A voucher or sub-ledger's Add/Edit page
 * sets it when it is created ({@link #set}); {@link UiStyleBaseline} then resolves expected values
 * from that form's sheet first and the {@code Common} sheet second. Outside any form (no
 * scope set) only {@code Common} applies. Reset at the start of every test by {@code TestListener}.
 */
public final class UiStyleScope {

    private UiStyleScope() {}

    private static final ThreadLocal<VoucherDomain> CURRENT_VOUCHER = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_SHEET = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_DOMAIN_KEY = new ThreadLocal<>();

    public static void set(VoucherDomain domain) {
        CURRENT_VOUCHER.set(domain);
        CURRENT_SHEET.set(domain == null || domain == VoucherDomain.COMMON ? null : domain.name());
        CURRENT_DOMAIN_KEY.remove();
    }

    public static void set(SubLedgerDomain domain) {
        CURRENT_VOUCHER.remove();
        CURRENT_SHEET.set("SubLedger");
        CURRENT_DOMAIN_KEY.set(domain != null ? domain.name() : null);
    }

    public static void set(String sheetName, String domainKey) {
        CURRENT_VOUCHER.remove();
        CURRENT_SHEET.set(sheetName);
        CURRENT_DOMAIN_KEY.set(domainKey);
    }

    public static void clear() {
        CURRENT_VOUCHER.remove();
        CURRENT_SHEET.remove();
        CURRENT_DOMAIN_KEY.remove();
    }

    /** The current form's baseline sheet name ({@code GV}/{@code AR}/{@code AP}/{@code SubLedger}/...), or null. */
    public static String sheetName() {
        return CURRENT_SHEET.get();
    }

    /** The current domain key for sub-ledger ({@code VENDOR}, {@code CUSTOMER}, ...), or null. */
    public static String domainKey() {
        return CURRENT_DOMAIN_KEY.get();
    }

    /** The current voucher domain if validating a finance voucher, or null. */
    public static VoucherDomain voucherDomain() {
        return CURRENT_VOUCHER.get();
    }
}
