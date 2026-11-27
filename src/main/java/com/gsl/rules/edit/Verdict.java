package com.gsl.rules.edit;

/**
 * The outcome of one rule for one request, carrying the rule id and layer so a report can say WHICH rule decided, a stable {@code code}
 * (the domain's own key for the expectation, e.g. a {@code NegativeValidation} constant name) and the human message.
 */
public record Verdict(Outcome outcome, String ruleId, RuleLayer layer, String code, String message) {

    public enum Outcome {
        /** The request is accepted by this rule. */
        ALLOWED,
        /** The application rejects the request (a save error, a blocked revert). */
        REJECTED,
        /** The field is not editable at all (disabled in the UI). */
        LOCKED,
        /** The rule has nothing to say about this request. */
        NOT_APPLICABLE
    }

    public static Verdict allowed(EditRule<?, ?> rule) {
        return new Verdict(Outcome.ALLOWED, rule.id(), rule.layer(), "", "");
    }

    public static Verdict rejected(EditRule<?, ?> rule, String code, String message) {
        return new Verdict(Outcome.REJECTED, rule.id(), rule.layer(), code, message);
    }

    public static Verdict locked(EditRule<?, ?> rule, String code, String message) {
        return new Verdict(Outcome.LOCKED, rule.id(), rule.layer(), code, message);
    }

    public static Verdict notApplicable(EditRule<?, ?> rule) {
        return new Verdict(Outcome.NOT_APPLICABLE, rule.id(), rule.layer(), "", "");
    }

    public boolean blocks() {
        return outcome == Outcome.REJECTED || outcome == Outcome.LOCKED;
    }
}
