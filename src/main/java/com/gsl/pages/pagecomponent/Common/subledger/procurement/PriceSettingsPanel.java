package com.gsl.pages.pagecomponent.Common.subledger.procurement;

import com.gsl.pages.enums.master.MarkdownOnItemOption;
import com.gsl.pages.enums.master.PopulateBasicPriceOption;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.pages.pagecomponent.Common.subledger.common.DependentFieldPanel;
import com.gsl.testdata.scenario.master.DependentFieldRule;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Common sub-component for "Price Settings" inside Sub-Ledger Procurement tab:
 * Populate Item Basic Price (parent combo) + Apply %, Markdown on Item, Round Off, Multiples of (dependent children).
 */
public class PriceSettingsPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By BASIC_PRICE_INPUT = LabeledFieldLocator.inputFor(WINDOW_CONTAINER, SubLedgerFieldLabel.POPULATE_ITEM_BASIC_PRICE.label());
        private static final By APPLY_PCT_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-box-layout-ct') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MARKDOWN_ON_ITEM.label() + "')]]]//label[.//span[normalize-space()='" + SubLedgerFieldLabel.APPLY.label() + "' or contains(normalize-space(),'" + SubLedgerFieldLabel.APPLY.label() + "')]]/following-sibling::div//input");
        private static final By MARKDOWN_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MARKDOWN_ON_ITEM.label() + "')]]/following-sibling::div//input");
        private static final By ROUND_OFF_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-box-layout-ct') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.ROUND_OFF.label() + "')]]]//label[.//span[normalize-space()='" + SubLedgerFieldLabel.ROUND_OFF.label() + ":' or contains(normalize-space(),'" + SubLedgerFieldLabel.ROUND_OFF.label() + "')]]/following-sibling::div//input");
        private static final By MULTIPLES_OF_INPUT = By.xpath(WINDOW_CONTAINER
                + "//div[contains(@class,'x-box-layout-ct') and .//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.ROUND_OFF.label() + "')]]]//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.IN_MULTIPLES_OF.label() + "')]]/following-sibling::div//input");
    }

    public PriceSettingsPanel selectBasicPricePopulation(PopulateBasicPriceOption option) {
        if (option != null) {
            Combo.select(Loc.BASIC_PRICE_INPUT, SubLedgerFieldLabel.POPULATE_ITEM_BASIC_PRICE.label(), option);
        }
        return this;
    }

    public PriceSettingsPanel selectBasicPricePopulation(String populateOption) {
        if (populateOption != null && !populateOption.isBlank()) {
            Combo.select(Loc.BASIC_PRICE_INPUT, SubLedgerFieldLabel.POPULATE_ITEM_BASIC_PRICE.label(), populateOption);
        }
        return this;
    }

    public PriceSettingsPanel setPriceCalculationRule(String applyPct, MarkdownOnItemOption markdownOption, String roundOff, String multiplesOf) {
        if (applyPct != null && !applyPct.isBlank()) {
            TextField.set(Loc.APPLY_PCT_INPUT, SubLedgerFieldLabel.APPLY.label(), applyPct);
        }
        if (markdownOption != null) {
            Combo.select(Loc.MARKDOWN_INPUT, SubLedgerFieldLabel.MARKDOWN_ON_ITEM.label(), markdownOption);
        }
        if (roundOff != null && !roundOff.isBlank()) {
            Combo.select(Loc.ROUND_OFF_INPUT, SubLedgerFieldLabel.ROUND_OFF.label(), roundOff);
        }
        if (multiplesOf != null && !multiplesOf.isBlank()) {
            TextField.set(Loc.MULTIPLES_OF_INPUT, SubLedgerFieldLabel.IN_MULTIPLES_OF.label(), multiplesOf);
        }
        return this;
    }

    public PriceSettingsPanel setPriceCalculationRule(String applyPct, String markdownItem, String roundOff, String multiplesOf) {
        if (applyPct != null && !applyPct.isBlank()) {
            TextField.set(Loc.APPLY_PCT_INPUT, SubLedgerFieldLabel.APPLY.label(), applyPct);
        }
        if (markdownItem != null && !markdownItem.isBlank()) {
            Combo.select(Loc.MARKDOWN_INPUT, SubLedgerFieldLabel.MARKDOWN_ON_ITEM.label(), markdownItem);
        }
        if (roundOff != null && !roundOff.isBlank()) {
            Combo.select(Loc.ROUND_OFF_INPUT, SubLedgerFieldLabel.ROUND_OFF.label(), roundOff);
        }
        if (multiplesOf != null && !multiplesOf.isBlank()) {
            TextField.set(Loc.MULTIPLES_OF_INPUT, SubLedgerFieldLabel.IN_MULTIPLES_OF.label(), multiplesOf);
        }
        return this;
    }

    public PriceSettingsPanel configurePriceSettings(PopulateBasicPriceOption option, String applyPct,
                                                     MarkdownOnItemOption markdownOption, String roundOff, String multiplesOf) {
        if (option != null) {
            selectBasicPricePopulation(option);
            if (!option.enablesCalculationDefinition()) {
                for (DependentFieldRule.Child child : DependentFieldRule.ComboRule.PRICE_SETTINGS.children()) {
                    DependentFieldPanel.assertChildEnabledState(WINDOW_CONTAINER, child, false);
                }
                return this;
            }
        }
        return setPriceCalculationRule(applyPct, markdownOption, roundOff, multiplesOf);
    }
}
