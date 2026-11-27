package com.gsl.enums;

/**
 * A business capability a test genuinely verifies (as opposed to the {@link AppOperation} it performs
 * or the {@link TestScope} it belongs to). Tag a test with a feature only when it asserts that
 * capability's behaviour — merely using it during setup (e.g. an approval workflow as backfill, the list
 * utility inside a Create test) does not qualify.
 */
public enum AppFeature {
    /** Approval workflow behaviour: approver assignment, status, hierarchy, transitions. */
    APPROVAL,
    /** Audit-trail behaviour: the audit/snapshot (aud2) and API audit-log checks a save, edit, delete or revert must leave behind. */
    AUDIT,
    /** Finance list-page behaviour: paging, sort, filters, document search (see {@link ListCheck}). */
    LIST_VIEW,
    /** Document attachment behaviour: upload through the paperclip panel, panel listing and the stored row (see ATTACHMENT_FRAMEWORK_GUIDE). The attach steps inside shared voucher flows run only for tests tagged with it. */
    ATTACHMENT,
    /** Role management / role-based access enforcement. */
    ROLE,
    /** Profile management / profile-based access enforcement. */
    PROFILE
}
