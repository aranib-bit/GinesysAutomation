package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.pagecomponent.Common.subledger.common.DocumentSettingsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.procurement.IncomingLogisticsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.procurement.ItemSettingsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.procurement.OrderSettingsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.procurement.PaymentSettingsPanel;
import com.gsl.pages.pagecomponent.Common.subledger.procurement.PriceSettingsPanel;
import com.gsl.utils.Selenium.tab.ExtJsTabs;

/**
 * Common Procurement tab coordinator inside any Sub-Ledger Add/Edit modal window.
 * Composes sub-panels:
 * <ul>
 *   <li>{@link #itemSettings()}: RSP/WSP markup %, round-off, multiples</li>
 *   <li>{@link #priceSettings()}: Populate basic price, markdown, calculation rules</li>
 *   <li>{@link #orderSettings()}: PO currency, delivery days, buffer days, PO limit</li>
 *   <li>{@link #paymentSettings()}: Allow Cash Discount + Discount % / Allowed Days</li>
 *   <li>{@link #documentSettings()}: Tax Region, Trade Group, Purchase Term, Form, Due Date Basis, Consignment</li>
 *   <li>{@link #incomingLogistics()}: Logistics and Gate Entry checkboxes</li>
 * </ul>
 */
public class SubLedgerProcurementTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private final ItemSettingsPanel itemSettings = new ItemSettingsPanel();
    private final PriceSettingsPanel priceSettings = new PriceSettingsPanel();
    private final OrderSettingsPanel orderSettings = new OrderSettingsPanel();
    private final PaymentSettingsPanel paymentSettings = new PaymentSettingsPanel();
    private final DocumentSettingsPanel documentSettings = new DocumentSettingsPanel();
    private final IncomingLogisticsPanel incomingLogistics = new IncomingLogisticsPanel();

    public SubLedgerProcurementTab switchToTab() {
        ExtJsTabs.select(WINDOW_CONTAINER, SubLedgerTab.PROCUREMENT.label());
        return this;
    }

    public ItemSettingsPanel itemSettings() {
        return itemSettings;
    }

    public PriceSettingsPanel priceSettings() {
        return priceSettings;
    }

    public OrderSettingsPanel orderSettings() {
        return orderSettings;
    }

    public DocumentSettingsPanel documentSettings() {
        return documentSettings;
    }

    public IncomingLogisticsPanel incomingLogistics() {
        return incomingLogistics;
    }

    public SubLedgerProcurementTab selectTaxRegion(String taxRegion) {
        documentSettings.selectTaxRegion(taxRegion);
        return this;
    }

    public SubLedgerProcurementTab selectTradeGroup(String tradeGroup) {
        documentSettings.selectTradeGroup(tradeGroup);
        return this;
    }

    public SubLedgerProcurementTab selectPurchaseTerm(String purchaseTerm) {
        documentSettings.selectTerm(purchaseTerm);
        return this;
    }

    public SubLedgerProcurementTab selectPurchaseForm(String purchaseForm) {
        documentSettings.selectForm(purchaseForm);
        return this;
    }

    public SubLedgerProcurementTab selectForm(String form) {
        return selectPurchaseForm(form);
    }

    public SubLedgerProcurementTab selectDueDateBasis(String basis) {
        documentSettings.selectDueDateBasis(basis);
        return this;
    }

    public SubLedgerProcurementTab setAllowConsignment(boolean allow) {
        documentSettings.setAllowConsignment(allow);
        return this;
    }

    public PaymentSettingsPanel paymentSettings() {
        return paymentSettings;
    }

    public SubLedgerProcurementTab setAllowCashDiscount(boolean allow) {
        paymentSettings.setAllowCashDiscount(allow);
        return this;
    }

    public SubLedgerProcurementTab setCashDiscount(boolean allow, String pct, String days) {
        paymentSettings.setCashDiscount(allow, pct, days);
        return this;
    }

    public SubLedgerProcurementTab setRspMarkup(String markupPct, String roundOff, String multiplesOf) {
        itemSettings.setRspMarkup(markupPct, roundOff, multiplesOf);
        return this;
    }

    public SubLedgerProcurementTab setWspMarkup(String markupPct, String roundOff, String multiplesOf) {
        itemSettings.setWspMarkup(markupPct, roundOff, multiplesOf);
        return this;
    }

    public SubLedgerProcurementTab selectBasicPricePopulation(String option) {
        priceSettings.selectBasicPricePopulation(option);
        return this;
    }

    public SubLedgerProcurementTab setPriceCalculationRule(String applyPct, String markdownItem, String roundOff, String multiplesOf) {
        priceSettings.setPriceCalculationRule(applyPct, markdownItem, roundOff, multiplesOf);
        return this;
    }

    public SubLedgerProcurementTab setOrderSettings(String currency, String deliverDays, String bufferDays, String poLimit) {
        orderSettings.selectCurrency(currency);
        orderSettings.setDeliverWithinDays(deliverDays);
        orderSettings.setBufferTimeDays(bufferDays);
        orderSettings.setPoLimitAmount(poLimit);
        return this;
    }

    public SubLedgerProcurementTab setLogisticsSettings(boolean logisticsApplicable, boolean gateEntryApplicable) {
        return setLogisticsSettings(logisticsApplicable, gateEntryApplicable, false);
    }

    public SubLedgerProcurementTab setLogisticsSettings(boolean logisticsApplicable, boolean gateEntryApplicable, boolean baleWiseQty) {
        incomingLogistics.setLogisticsApplicable(logisticsApplicable);
        incomingLogistics.setGateEntryApplicable(gateEntryApplicable);
        incomingLogistics.setEnableBaleWiseQty(baleWiseQty);
        return this;
    }
}
