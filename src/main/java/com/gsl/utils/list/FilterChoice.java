package com.gsl.utils.list;

/**
 * One entry of a column's checkbox-list filter: the label the filter flyout shows and the value the list view
 * (database) holds for it. Implemented by the per-column choice enums ({@code PaymentStatus}, {@code ApprovalStatus}, ...)
 * so a caller names a status once, in a type-safe way, and both the UI step and the expected-data query use it.
 */
public interface FilterChoice {

    /** The checkbox label exactly as the filter flyout shows it. */
    String screenLabel();

    /** The value the list view holds for this choice (often the same as the label). */
    String dbValue();
}
