package com.gsl.pages.pagecomponent.Common.subledger.common;

import com.gsl.driver.DriverManager;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.testdata.scenario.master.DependentFieldRule;
import com.gsl.utils.Selenium.field.Checkbox;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.FixedOption;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Generic page helper for a {@link DependentFieldRule}: parent toggle plus dependent children,
 * driven by the central {@link Checkbox}/{@link TextField} controls and label-anchored locators
 * (no positional xpath indexes). Reused by every panel that hosts a conditional-field rule.
 */
public class DependentFieldPanel {

    private final String containerScope;
    private final DependentFieldRule rule;
    private final By parentLocator;

    /** Parent located by its label via {@link LabeledFieldLocator#checkboxFor}. */
    public DependentFieldPanel(String containerScope, DependentFieldRule rule) {
        this(containerScope, rule, LabeledFieldLocator.checkboxFor(containerScope, rule.parent().label()));
    }

    /** Parent located by an already proven panel locator (keeps existing locators authoritative). */
    public DependentFieldPanel(String containerScope, DependentFieldRule rule, By parentLocator) {
        this.containerScope = containerScope;
        this.rule = rule;
        this.parentLocator = parentLocator;
    }

    public DependentFieldRule rule() {
        return rule;
    }

    public DependentFieldPanel setParent(boolean on) {
        Checkbox.set(parentLocator, rule.parent().label(), on);
        return this;
    }

    private By childLocator(DependentFieldRule.Child child) {
        return child.kind() == DependentFieldRule.Kind.CHECKBOX
                ? LabeledFieldLocator.checkboxFor(containerScope, child.label().label())
                : LabeledFieldLocator.inputFor(containerScope, child.label().label());
    }

    /**
     * Sets a child. TEXT/DATE children: null leaves the field untouched, blank leaves it empty;
     * CHECKBOX children: value is "true"/"false" (null = untouched);
     * COMBO children: selects option text natively.
     */
    public DependentFieldPanel setChild(SubLedgerFieldLabel label, String value) {
        DependentFieldRule.Child child = rule.child(label);
        if (value == null) {
            return this;
        }
        By locator = childLocator(child);
        if (child.kind() == DependentFieldRule.Kind.CHECKBOX) {
            Checkbox.set(locator, label.label(), Boolean.parseBoolean(value));
        } else if (child.kind() == DependentFieldRule.Kind.COMBO && !value.isBlank()) {
            Combo.select(locator, label.label(), value);
        } else if (!value.isBlank()) {
            TextField.set(locator, label.label(), value);
        }
        return this;
    }

    /** Selects a fixed-option enum on a COMBO child. */
    public DependentFieldPanel setChild(SubLedgerFieldLabel label, FixedOption option) {
        if (option == null) {
            return this;
        }
        DependentFieldRule.Child child = rule.child(label);
        Combo.select(childLocator(child), label.label(), option);
        return this;
    }

    /** True when the child control is present, enabled and not read-only (UI-state check). */
    public boolean isChildEnabled(SubLedgerFieldLabel label) {
        return isFieldEnabled(containerScope, rule.child(label));
    }

    /** Shared static helper to check enabled state of any {@link DependentFieldRule.Child} in a scope. */
    public static boolean isFieldEnabled(String scope, DependentFieldRule.Child child) {
        By loc = child.kind() == DependentFieldRule.Kind.CHECKBOX
                ? LabeledFieldLocator.checkboxFor(scope, child.label().label())
                : LabeledFieldLocator.inputFor(scope, child.label().label());
        List<WebElement> found = DriverManager.getDriver().findElements(loc);
        if (found.isEmpty()) {
            return false;
        }
        WebElement el = found.get(0);
        return el.isEnabled() && el.getAttribute("readonly") == null;
    }

    /** Asserts that a dependent child's live enabled state matches {@code expectedEnabled}. */
    public static void assertChildEnabledState(String scope, DependentFieldRule.Child child, boolean expectedEnabled) {
        boolean actual = isFieldEnabled(scope, child);
        if (actual != expectedEnabled) {
            throw new AssertionError("Dependent field '" + child.label().label() + "' expected enabled="
                    + expectedEnabled + " but was " + actual);
        }
    }
}
