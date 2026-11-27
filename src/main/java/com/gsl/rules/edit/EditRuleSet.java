package com.gsl.rules.edit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The effective rules for one page: GLOBAL + the page's module + every family the page declares + the page's own rules, composed so the most
 * specific layer wins per rule id.
 */
public final class EditRuleSet<F, P> {

    private final Map<String, EditRule<F, P>> effective;
    private final List<String> overrides;

    private EditRuleSet(Map<String, EditRule<F, P>> effective, List<String> overrides) {
        this.effective = effective;
        this.overrides = overrides;
    }

    /**
     * @throws IllegalStateException when two rules share an id in the same layer, or a more specific rule replaces another without a reason.
     */
    public static <F, P> EditRuleSet<F, P> compose(List<EditRule<F, P>> rules) {
        List<EditRule<F, P>> ordered = new ArrayList<>(rules);
        ordered.sort(Comparator.comparingInt(r -> r.layer().precedence()));
        Map<String, EditRule<F, P>> byId = new LinkedHashMap<>();
        List<String> overrides = new ArrayList<>();
        for (EditRule<F, P> rule : ordered) {
            EditRule<F, P> existing = byId.get(rule.id());
            if (existing != null) {
                if (existing.layer() == rule.layer()) {
                    throw new IllegalStateException("[EditRuleSet] rule '" + rule.id() + "' is defined twice in layer " + rule.layer());
                }
                if (rule.overrideReason().isEmpty()) {
                    throw new IllegalStateException("[EditRuleSet] rule '" + rule.id() + "' (" + rule.layer() + ") replaces the "
                            + existing.layer() + " rule of the same id without an override reason");
                }
                overrides.add(rule.id() + ": " + existing.layer() + " -> " + rule.layer() + " (" + rule.overrideReason().get() + ")");
            }
            byId.put(rule.id(), rule);
        }
        return new EditRuleSet<>(byId, List.copyOf(overrides));
    }

    public List<EditRule<F, P>> rules() {
        return List.copyOf(effective.values());
    }

    /** Recorded discrepancies ("id: FROM -> TO (reason)") for the report and docs. */
    public List<String> overrides() {
        return overrides;
    }

    /** Every verdict for the request except NOT_APPLICABLE ones. */
    public List<Verdict> evaluate(EditAction action, F facts, P proposal) {
        List<Verdict> out = new ArrayList<>();
        for (EditRule<F, P> rule : effective.values()) {
            if (!rule.appliesTo(action)) continue;
            Verdict v = rule.evaluate(facts, proposal);
            if (v.outcome() != Verdict.Outcome.NOT_APPLICABLE) out.add(v);
        }
        return out;
    }

    /** The first blocking verdict (REJECTED or LOCKED), most specific layer first; empty when the request is allowed. */
    public Optional<Verdict> firstBlock(EditAction action, F facts, P proposal) {
        return evaluate(action, facts, proposal).stream()
                .filter(Verdict::blocks)
                .max(Comparator.comparingInt(v -> v.layer().precedence()));
    }

    /** SQL fragments of every applicable rule for the action, in rule order. */
    public List<SqlCriteria> claimCriteria(EditAction action) {
        List<SqlCriteria> out = new ArrayList<>();
        for (EditRule<F, P> rule : effective.values()) {
            if (rule.appliesTo(action)) rule.claimCriteria(action).ifPresent(out::add);
        }
        return out;
    }
}
