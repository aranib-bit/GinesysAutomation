package com.gsl.pages.pagecomponent.Common.subledger.procurement;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Common sub-component for "Item Settings" inside the Sub-Ledger Procurement tab:
 * Create Item with RSP as (Markup %, Round Off, Multiples of)
 * Create Item with WSP as (Markup %, Round Off, Multiples of).
 */
public class ItemSettingsPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By RSP_MARKUP_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREATE_ITEM_WITH_RSP_AS.label() + "')]]/following-sibling::div//input");
        private static final By RSP_ROUND_OFF_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-box-layout-ct') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREATE_ITEM_WITH_RSP_AS.label() + "')]]]//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MARKUP_ON_STD_RATE.label() + "')]]/following-sibling::div//input");
        private static final By RSP_MULTIPLES_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-box-layout-ct') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREATE_ITEM_WITH_RSP_AS.label() + "')]]]//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.IN_MULTIPLES_OF.label() + "')]]/following-sibling::div//input");

        private static final By WSP_MARKUP_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREATE_ITEM_WITH_WSP_AS.label() + "')]]/following-sibling::div//input");
        private static final By WSP_ROUND_OFF_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-box-layout-ct') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREATE_ITEM_WITH_WSP_AS.label() + "')]]]//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MARKUP_ON_STD_RATE.label() + "')]]/following-sibling::div//input");
        private static final By WSP_MULTIPLES_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-box-layout-ct') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CREATE_ITEM_WITH_WSP_AS.label() + "')]]]//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.IN_MULTIPLES_OF.label() + "')]]/following-sibling::div//input");
    }

    public ItemSettingsPanel setRspMarkup(String markupPct, String roundOff, String multiplesOf) {
        if (markupPct != null && !markupPct.isBlank()) {
            TextField.set(Loc.RSP_MARKUP_INPUT, "RSP Markup %", markupPct);
        }
        if (roundOff != null && !roundOff.isBlank()) {
            Combo.select(Loc.RSP_ROUND_OFF_INPUT, "RSP Round Off", roundOff);
        }
        if (multiplesOf != null && !multiplesOf.isBlank()) {
            TextField.set(Loc.RSP_MULTIPLES_INPUT, "RSP Multiples of", multiplesOf);
            com.gsl.utils.Selenium.SeleniumUtils.pressTab(Loc.RSP_MULTIPLES_INPUT, "RSP Multiples of TAB");
        }
        return this;
    }

    public ItemSettingsPanel setWspMarkup(String markupPct, String roundOff, String multiplesOf) {
        if (markupPct != null && !markupPct.isBlank()) {
            TextField.set(Loc.WSP_MARKUP_INPUT, "WSP Markup %", markupPct);
        }
        if (roundOff != null && !roundOff.isBlank()) {
            Combo.select(Loc.WSP_ROUND_OFF_INPUT, "WSP Round Off", roundOff);
        }
        if (multiplesOf != null && !multiplesOf.isBlank()) {
            TextField.set(Loc.WSP_MULTIPLES_INPUT, "WSP Multiples of", multiplesOf);
            com.gsl.utils.Selenium.SeleniumUtils.pressTab(Loc.WSP_MULTIPLES_INPUT, "WSP Multiples of TAB");
        }
        return this;
    }
}
