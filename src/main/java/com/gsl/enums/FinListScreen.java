package com.gsl.enums;

/**
 * Finance list screens and the three names the list tests need for each: the read-model view behind its grid
 * ({@code NRV_*_LIST}), the {@code gridstate.statekey} under which the UI saves that grid's state (per user),
 * and the key used for its column mapping in {@link ListViewColumn}.
 * Add a constant here when a new list screen is brought under test.
 */
public enum FinListScreen {

    GV("General Voucher", "NRV_VOUCHER_GENERAL_LIST", "generalVoucherList"),
    AP("AP Voucher", "NRV_VOUCHER_AP_LIST", "aplVoucherList"),
    AR("AR Voucher", "NRV_VOUCHER_AR_LIST", "arlVoucherList"),
    CONTRA("Contra Voucher", "NRV_VOUCHER_CONTRA_LIST", "contraVoucherList");

    private final String displayName;
    private final String view;
    private final String gridStateKey;

    FinListScreen(String displayName, String view, String gridStateKey) {
        this.displayName = displayName;
        this.view = view;
        this.gridStateKey = gridStateKey;
    }

    /** Name a person would use for this screen, for report text. */
    public String displayName() {
        return displayName;
    }

    /** The {@code NRV_*_LIST} view the grid reads. */
    public String view() {
        return view;
    }

    /** The {@code gridstate.statekey} the UI stores this grid's state under. */
    public String gridStateKey() {
        return gridStateKey;
    }

    /** Key of this screen in {@link ListViewColumn}. */
    public String columnMapKey() {
        return name();
    }
}
