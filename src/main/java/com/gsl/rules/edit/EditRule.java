package com.gsl.rules.edit;

import java.util.Optional;

/**
 * One business rule about editing a document. Generic mechanics only: {@code F} is the facts type, {@code P} the proposal type, both
 * supplied by the domain package (e.g. {@code com.gsl.rules.edit.finance}).
 */
public interface EditRule<F, P> {

    /** Stable id; the same id in a more specific layer replaces this rule (see {@link #overrideReason()}). */
    String id();

    RuleLayer layer();

    boolean appliesTo(EditAction action);

    Verdict evaluate(F facts, P proposal);

    /** SQL form for pushing the rule into a claim query, when the rule has one. */
    default Optional<SqlCriteria> claimCriteria(EditAction action) {
        return Optional.empty();
    }

    /**
     * Required when this rule replaces a rule with the same id from a less specific layer - the recorded "discrepancy". A silent
     * override is not allowed: composing the set fails fast without a reason.
     */
    default Optional<String> overrideReason() {
        return Optional.empty();
    }
}
