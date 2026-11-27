package com.gsl.testdata.scenario.master;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;

import java.util.List;
import java.util.function.Predicate;

/**
 * Data-only spec of a conditional-field rule: one parent toggle (checkbox) and the child
 * fields that depend on it, each either {@link Mode#MANDATORY} or {@link Mode#OPTIONAL}
 * once the parent is enabled. Defined once and consumed by every layer (page component,
 * template loader, scenarios, test, unit test) - never re-encoded as literals.
 *
 * <p>Pure Java: no Selenium, no I/O. Add a new rule instance to reuse for another master.
 * See {@code docs/architecture/LAYER_SEGREGATION_PLAN.md} section 7a.
 */
public enum DependentFieldRule {

    /** Allow Cash Discount ON makes Discount % and Allowed Days mandatory. */
    CASH_DISCOUNT(SubLedgerFieldLabel.ALLOW_CASH_DISCOUNT,
            new Child(SubLedgerFieldLabel.DISCOUNT_PCT, Mode.MANDATORY, Kind.TEXT),
            new Child(SubLedgerFieldLabel.ALLOWED_DAYS, Mode.MANDATORY, Kind.TEXT)),

    /** Logistics Applicable ON allows Enable Bale wise Quantity, which is optional. */
    LOGISTICS(SubLedgerFieldLabel.LOGISTICS_APPLICABLE,
            new Child(SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY, Mode.OPTIONAL, Kind.CHECKBOX));

    /** Whether a child must be filled when the parent is on. */
    public enum Mode { MANDATORY, OPTIONAL }

    /** How the child is entered on screen (drives which central control the page helper uses). */
    public enum Kind { TEXT, CHECKBOX, COMBO, DATE }

    /**
     * Combo-driven dependent-field rule: maps a parent combo label to its children and
     * determines whether a child is enabled for a given selected {@link com.gsl.utils.Selenium.field.FixedOption}.
     */
    public enum ComboRule {
        CREDIT_VERIFICATION(SubLedgerFieldLabel.CREDIT_RULE_VIOLATION,
                List.of(
                        new Child(SubLedgerFieldLabel.INVOICE_CREDIT_LIMIT, Mode.OPTIONAL, Kind.TEXT),
                        new Child(SubLedgerFieldLabel.TOLERANCE, Mode.OPTIONAL, Kind.TEXT),
                        new Child(SubLedgerFieldLabel.OVERDUE_DAYS, Mode.OPTIONAL, Kind.TEXT),
                        new Child(SubLedgerFieldLabel.OVERDUE_AMOUNT, Mode.OPTIONAL, Kind.TEXT)
                )),
        PRICE_SETTINGS(SubLedgerFieldLabel.POPULATE_ITEM_BASIC_PRICE,
                List.of(
                        new Child(SubLedgerFieldLabel.APPLY, Mode.OPTIONAL, Kind.TEXT),
                        new Child(SubLedgerFieldLabel.MARKDOWN_ON_ITEM, Mode.OPTIONAL, Kind.COMBO),
                        new Child(SubLedgerFieldLabel.ROUND_OFF, Mode.OPTIONAL, Kind.COMBO),
                        new Child(SubLedgerFieldLabel.IN_MULTIPLES_OF, Mode.OPTIONAL, Kind.TEXT)
                )),
        GST_REGISTRATION(SubLedgerFieldLabel.GST_CATEGORY,
                List.of(
                        new Child(SubLedgerFieldLabel.GST_IDENTIFICATION_NO, Mode.MANDATORY, Kind.TEXT),
                        new Child(SubLedgerFieldLabel.GST_STATE, Mode.MANDATORY, Kind.COMBO),
                        new Child(SubLedgerFieldLabel.TAXPAYER_TYPE, Mode.OPTIONAL, Kind.COMBO),
                        new Child(SubLedgerFieldLabel.GSTIN_STATUS, Mode.OPTIONAL, Kind.COMBO),
                        new Child(SubLedgerFieldLabel.GSTIN_VERIFIED_ON, Mode.OPTIONAL, Kind.DATE)
                ));

        private final SubLedgerFieldLabel parent;
        private final List<Child> children;

        ComboRule(SubLedgerFieldLabel parent, List<Child> children) {
            this.parent = parent;
            this.children = children;
        }

        public SubLedgerFieldLabel parent() { return parent; }
        public List<Child> children() { return children; }

        public boolean isChildEnabledFor(com.gsl.utils.Selenium.field.FixedOption option, SubLedgerFieldLabel child) {
            if (option == null) return false;
            if (this == CREDIT_VERIFICATION && option instanceof com.gsl.pages.enums.master.CreditRuleViolationOption cr) {
                return switch (child) {
                    case INVOICE_CREDIT_LIMIT, TOLERANCE -> cr.isCreditLimitEnabled();
                    case OVERDUE_DAYS, OVERDUE_AMOUNT -> cr.isOverdueEnabled();
                    default -> false;
                };
            }
            if (this == PRICE_SETTINGS && option instanceof com.gsl.pages.enums.master.PopulateBasicPriceOption pb) {
                return pb.enablesCalculationDefinition();
            }
            if (this == GST_REGISTRATION && option instanceof com.gsl.pages.enums.master.GstCategoryOption gc) {
                return gc.enablesGstFields();
            }
            return false;
        }
    }

    /** One dependent field. */
    public record Child(SubLedgerFieldLabel label, Mode mode, Kind kind) {
    }

    private final SubLedgerFieldLabel parent;
    private final List<Child> children;

    DependentFieldRule(SubLedgerFieldLabel parent, Child... children) {
        this.parent = parent;
        this.children = List.of(children);
    }

    public SubLedgerFieldLabel parent() {
        return parent;
    }

    public List<Child> children() {
        return children;
    }

    public List<Child> mandatoryChildren() {
        return children.stream().filter(c -> c.mode() == Mode.MANDATORY).toList();
    }

    public List<Child> optionalChildren() {
        return children.stream().filter(c -> c.mode() == Mode.OPTIONAL).toList();
    }

    public Child child(SubLedgerFieldLabel label) {
        return children.stream().filter(c -> c.label() == label).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(label + " is not a child of " + this));
    }

    /**
     * Mandatory children left unfilled for the given parent state. Empty when the parent is off
     * (children are ignored) or every mandatory child has a value.
     */
    public List<Child> missingMandatory(boolean parentOn, Predicate<SubLedgerFieldLabel> filled) {
        if (!parentOn) {
            return List.of();
        }
        return mandatoryChildren().stream().filter(c -> !filled.test(c.label())).toList();
    }

    /** True when the app is expected to block Save for this parent state and fill level. */
    public boolean expectsSaveBlocked(boolean parentOn, Predicate<SubLedgerFieldLabel> filled) {
        return !missingMandatory(parentOn, filled).isEmpty();
    }
}
