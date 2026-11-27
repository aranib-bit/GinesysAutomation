package com.gsl.pages.pagecomponent.Common.subledger.procurement;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Common sub-component for "Order Settings" inside Sub-Ledger Procurement tab:
 * PO Booking Currency, Deliver within days, Buffer time allowed days, PO Limit amount.
 */
public class OrderSettingsPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By CURRENCY_INPUT = LabeledFieldLocator.inputFor(WINDOW_CONTAINER, SubLedgerFieldLabel.PO_BOOKING_CURRENCY.label());
        private static final By DELIVER_DAYS_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.DELIVER_ORDER_WITHIN.label() + "')]]/following-sibling::div//input");
        private static final By BUFFER_DAYS_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.BUFFER_TIME_ALLOWED.label() + "')]]/following-sibling::div//input");
        private static final By PO_LIMIT_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.PO_LIMIT.label() + "')]]/following-sibling::div//input");
    }

    public OrderSettingsPanel selectCurrency(String currency) {
        if (currency != null && !currency.isBlank()) {
            Combo.select(Loc.CURRENCY_INPUT, SubLedgerFieldLabel.PO_BOOKING_CURRENCY.label(), currency);
        }
        return this;
    }

    public OrderSettingsPanel setDeliverWithinDays(String days) {
        if (days != null && !days.isBlank()) {
            TextField.set(Loc.DELIVER_DAYS_INPUT, SubLedgerFieldLabel.DELIVER_ORDER_WITHIN.label(), days);
        }
        return this;
    }

    public OrderSettingsPanel setBufferTimeDays(String days) {
        if (days != null && !days.isBlank()) {
            TextField.set(Loc.BUFFER_DAYS_INPUT, SubLedgerFieldLabel.BUFFER_TIME_ALLOWED.label(), days);
        }
        return this;
    }

    public OrderSettingsPanel setPoLimitAmount(String amount) {
        if (amount != null && !amount.isBlank()) {
            TextField.set(Loc.PO_LIMIT_INPUT, SubLedgerFieldLabel.PO_LIMIT.label(), amount);
        }
        return this;
    }
}
