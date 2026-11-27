package com.gsl.pages.enums.Finance.Operations.Common;

import com.gsl.utils.list.FilterChoice;

/** "Payment Status" checkbox filter of the AP voucher list (labels from the live flyout; list view column {@code paymentstatus}). */
public enum PaymentStatus implements FilterChoice {

    NOT_INITIATED("Not Initiated"),
    INITIATED("Initiated"),
    SUBMITTED("Submitted"),
    SUCCESS("Success"),
    FAILED("Failed"),
    NOT_APPLICABLE("Not Applicable");

    private final String label;

    PaymentStatus(String label) {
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
