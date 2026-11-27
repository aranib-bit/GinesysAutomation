package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

import com.gsl.utils.list.ColumnOperation;
import com.gsl.driver.DriverManager;
import com.gsl.enums.WaitType;
import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.GridColumnMenu;
import com.gsl.utils.Selenium.SeleniumUtils;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Drives a checkbox-list filter flyout (e.g. Payment Status, Approval Status): afterwards exactly the requested labels are ticked. */
final class ChoiceFlyout {

    private ChoiceFlyout() {
    }

    static void apply(IVoucherListColumn column, ColumnOperation.Choice op, List<String> trail) {
        FilterFlyoutDom.Kind kind = FilterFlyoutDom.openFiltersFlyout(column);
        trail.add("opened Filters flyout (kind " + kind + ")");
        if (kind != FilterFlyoutDom.Kind.CHOICE) {
            throw new OperationFailure(OperationResult.Reason.TYPE_MISMATCH,
                    "the Filters flyout of [" + column.headerText() + "] is a " + kind + " flyout, not a checkbox list");
        }

        Map<String, Boolean> offered = readStates();
        trail.add("flyout offers " + offered.keySet());
        List<String> missing = op.labels().stream().filter(l -> !offered.containsKey(l)).toList();
        if (!missing.isEmpty()) {
            throw new OperationFailure(OperationResult.Reason.OPTION_NOT_OFFERED,
                    "option(s) " + missing + " are not offered by [" + column.headerText() + "]; available: " + offered.keySet());
        }

        for (Map.Entry<String, Boolean> entry : offered.entrySet()) {
            boolean wanted = op.labels().contains(entry.getKey());
            if (wanted == entry.getValue()) {
                continue;
            }
            SeleniumUtils.clickWithStaleRetry(FilterFlyoutDom.choiceItem(entry.getKey()), WaitType.CLICKABLE,
                    column.headerText() + "_CHOICE_" + entry.getKey());
            trail.add((wanted ? "ticked " : "unticked ") + entry.getKey());
            FilterFlyoutDom.settle(column.headerText() + "_CHOICE_COMMIT");
        }

        Map<String, Boolean> after = readStates();
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, Boolean> entry : after.entrySet()) {
            if (entry.getValue() != op.labels().contains(entry.getKey())) {
                wrong.add(entry.getKey() + (entry.getValue() ? " (ticked)" : " (not ticked)"));
            }
        }
        if (!wrong.isEmpty()) {
            throw new OperationFailure(OperationResult.Reason.FILTER_NOT_APPLIED,
                    "after the clicks the flyout shows unexpected state: " + wrong);
        }
        trail.add("verified ticked = " + op.labels());
        GridColumnMenu.closeAnyOpenMenu();
    }

    /** Label to ticked-state of every checkbox entry of the open flyout, in screen order. */
    private static Map<String, Boolean> readStates() {
        Map<String, Boolean> states = new LinkedHashMap<>();
        for (WebElement item : DriverManager.getDriver().findElements(FilterFlyoutDom.allChoiceItems())) {
            String label = item.getAttribute("textContent").trim();
            states.put(label, "true".equals(item.getAttribute("aria-checked")));
        }
        return states;
    }
}
