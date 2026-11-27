package com.gsl.rules.edit.finance;

import com.gsl.rules.edit.EditAction;
import com.gsl.rules.edit.EditRule;
import com.gsl.rules.edit.RuleLayer;
import com.gsl.rules.edit.SqlCriteria;
import com.gsl.rules.edit.Verdict;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

/** Small helper so each Finance rule is one declaration instead of one class: id, layer, actions, evaluator, optional SQL form. */
final class FinanceRule implements EditRule<VoucherEditFacts, EditProposal> {

    /** Evaluator that can return the rule's own verdicts via the rule reference it receives. */
    @FunctionalInterface
    interface Evaluator {
        Verdict apply(FinanceRule self, VoucherEditFacts facts, EditProposal proposal);
    }

    private final String id;
    private final RuleLayer layer;
    private final Set<EditAction> actions;
    private final Evaluator evaluator;
    private final BiFunction<FinanceRule, EditAction, Optional<SqlCriteria>> criteria;
    private final String overrideReason;

    FinanceRule(String id, RuleLayer layer, Set<EditAction> actions, Evaluator evaluator,
                BiFunction<FinanceRule, EditAction, Optional<SqlCriteria>> criteria, String overrideReason) {
        this.id = id;
        this.layer = layer;
        this.actions = EnumSet.copyOf(actions);
        this.evaluator = evaluator;
        this.criteria = criteria;
        this.overrideReason = overrideReason;
    }

    static FinanceRule of(String id, RuleLayer layer, Set<EditAction> actions, Evaluator evaluator) {
        return new FinanceRule(id, layer, actions, evaluator, (r, a) -> Optional.empty(), null);
    }

    FinanceRule withCriteria(BiFunction<FinanceRule, EditAction, Optional<SqlCriteria>> c) {
        return new FinanceRule(id, layer, actions, evaluator, c, overrideReason);
    }

    FinanceRule overriding(String reason) {
        return new FinanceRule(id, layer, actions, evaluator, criteria, reason);
    }

    @Override public String id() { return id; }

    @Override public RuleLayer layer() { return layer; }

    @Override public boolean appliesTo(EditAction action) { return actions.contains(action); }

    @Override public Verdict evaluate(VoucherEditFacts facts, EditProposal proposal) {
        return evaluator.apply(this, facts, proposal);
    }

    @Override public Optional<SqlCriteria> claimCriteria(EditAction action) { return criteria.apply(this, action); }

    @Override public Optional<String> overrideReason() { return Optional.ofNullable(overrideReason); }
}
