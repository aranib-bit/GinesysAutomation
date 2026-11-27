package com.gsl.pages.enums.Finance.Operations.Common;

import com.gsl.utils.list.FilterChoice;

/** "Approval Status" checkbox filter of the AP voucher list (labels from the live flyout; list view column {@code approvalstatusdisplay}). */
public enum ApprovalStatus implements FilterChoice {

    DRAFT("Draft"),
    NOT_APPLICABLE("Not Applicable"),
    PENDING_FOR_APPROVAL("Pending for Approval"),
    APPROVAL_IN_PROGRESS("Approval in Progress"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn"),
    REVERTED("Reverted");

    private final String label;

    ApprovalStatus(String label) {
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
