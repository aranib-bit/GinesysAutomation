package com.gsl.pages.enums.Finance.Operations.Common;

import com.gsl.utils.list.FilterChoice;

/** "Payment Method" checkbox filter of the AP voucher list (labels from the live flyout; list view column {@code paymentmethod}). */
public enum PaymentMethod implements FilterChoice {

    MANUAL("Manual"),
    INTEGRATED("Integrated");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    @Override
    public String screenLabel() {
        return label;
    }

    @Override
    public String dbValue() {
        return label;
    }
}
