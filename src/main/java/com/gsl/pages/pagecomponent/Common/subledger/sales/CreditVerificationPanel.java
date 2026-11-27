package com.gsl.pages.pagecomponent.Common.subledger.sales;

import com.gsl.pages.enums.master.CreditRuleViolationOption;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.common.DependentFieldPanel;
import com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel;
import com.gsl.testdata.scenario.master.DependentFieldRule;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * L3 Section for "Credit Verification" inside Sub-Ledger Sales tab:
 * Credit Rule violation depends on (parent combo) + 4 dependent children
 * (Invoice Credit Limit, Tolerance %, Overdue Days, Overdue Amount).
 */
public class CreditVerificationPanel {

    public static final String ACTIVE_TAB_CONTAINER = DocumentSettingsPanel.ACTIVE_TAB_CONTAINER;

    private static final class Loc {
        private static final By CREDIT_RULE_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREDIT_RULE_VIOLATION.label() + "')]]/following-sibling::div//input");
        private static final By INVOICE_CREDIT_LIMIT_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.INVOICE_CREDIT_LIMIT.label() + "')]]/following-sibling::div//input");
        private static final By TOLERANCE_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.TOLERANCE.label() + "')]]/following-sibling::div//input");
        private static final By OVERDUE_DAYS_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.OVERDUE_DAYS.label() + "')]]/following-sibling::div//input");
        private static final By OVERDUE_AMOUNT_INPUT = By.xpath(ACTIVE_TAB_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.OVERDUE_AMOUNT.label() + "')]]/following-sibling::div//input");
    }

    public CreditVerificationPanel selectCreditRuleViolation(CreditRuleViolationOption option) {
        if (option != null) {
            Combo.select(Loc.CREDIT_RULE_INPUT, SubLedgerFieldLabel.CREDIT_RULE_VIOLATION.label(), option);
        }
        return this;
    }

    public CreditVerificationPanel setCreditLimit(String limit) {
        if (limit != null && !limit.isBlank()) {
            TextField.set(Loc.INVOICE_CREDIT_LIMIT_INPUT, SubLedgerFieldLabel.INVOICE_CREDIT_LIMIT.label(), limit);
        }
        return this;
    }

    public CreditVerificationPanel setTolerancePct(String tolerancePct) {
        if (tolerancePct != null && !tolerancePct.isBlank()) {
            TextField.set(Loc.TOLERANCE_INPUT, SubLedgerFieldLabel.TOLERANCE.label(), tolerancePct);
        }
        return this;
    }

    public CreditVerificationPanel setOverdueDays(String days) {
        if (days != null && !days.isBlank()) {
            TextField.set(Loc.OVERDUE_DAYS_INPUT, SubLedgerFieldLabel.OVERDUE_DAYS.label(), days);
        }
        return this;
    }

    public CreditVerificationPanel setOverdueAmount(String amount) {
        if (amount != null && !amount.isBlank()) {
            TextField.set(Loc.OVERDUE_AMOUNT_INPUT, SubLedgerFieldLabel.OVERDUE_AMOUNT.label(), amount);
        }
        return this;
    }

    /**
     * Applies the full Credit Verification rule: selects the parent option, verifies dependent
     * child enablement states, and populates enabled children only.
     */
    public CreditVerificationPanel configureCreditVerification(CreditRuleViolationOption option,
                                                               String creditLimit,
                                                               String tolerancePct,
                                                               String overdueDays,
                                                               String overdueAmount) {
        if (option != null) {
            selectCreditRuleViolation(option);
            for (DependentFieldRule.Child child : DependentFieldRule.ComboRule.CREDIT_VERIFICATION.children()) {
                boolean expected = DependentFieldRule.ComboRule.CREDIT_VERIFICATION.isChildEnabledFor(option, child.label());
                DependentFieldPanel.assertChildEnabledState(ACTIVE_TAB_CONTAINER, child, expected);
            }
            if (option.isCreditLimitEnabled()) {
                setCreditLimit(creditLimit);
                setTolerancePct(tolerancePct);
            }
            if (option.isOverdueEnabled()) {
                setOverdueDays(overdueDays);
                setOverdueAmount(overdueAmount);
            }
        }
        return this;
    }
}
