package com.gsl.rules.edit;

/** What is being asked of an edit rule. */
public enum EditAction {
    /** May this document be picked as the subject of an Edit scenario at all? */
    CLAIM_FOR_EDIT,
    /** May the document date be changed to {@code proposal.newDate}? */
    CHANGE_DATE,
    /** May the voucher number (document scheme) be changed? */
    CHANGE_VOUCHER_NO,
    /** May the document be reverted (un-posted) before the edit? */
    REVERT
}
