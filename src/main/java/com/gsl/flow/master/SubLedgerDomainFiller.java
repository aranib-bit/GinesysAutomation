package com.gsl.flow.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;
import com.gsl.reports.StepExecutor;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.validation.ui.UiValidationLevel;

import java.util.EnumMap;
import java.util.Map;

/**
 * Strategy interface for filling domain-specific tabs in Sub-Ledger windows
 * (e.g. Procurement, Sales, Production tabs for Vendors; Sales tab for Customers).
 * Uses an {@link EnumMap} registry rather than {@code if (domain == ...)} branches
 * per {@code PAGE_COMPONENT_OBJECT_GUIDE.md} section 5.
 */
@FunctionalInterface
public interface SubLedgerDomainFiller {

    void fillDomainTabs(SubLedgerMasterWindow page, SubLedgerData data);

    Map<SubLedgerDomain, SubLedgerDomainFiller> REGISTRY = createRegistry();

    private static Map<SubLedgerDomain, SubLedgerDomainFiller> createRegistry() {
        Map<SubLedgerDomain, SubLedgerDomainFiller> map = new EnumMap<>(SubLedgerDomain.class);
        map.put(SubLedgerDomain.VENDOR, SubLedgerDomainFiller::fillVendorDomainTabs);
        map.put(SubLedgerDomain.CUSTOMER, SubLedgerDomainFiller::fillCustomerDomainTabs);
        map.put(SubLedgerDomain.CHANNEL, (page, data) -> {});
        map.put(SubLedgerDomain.SUB_LEDGER_OTHER, (page, data) -> {});
        map.put(SubLedgerDomain.SUB_LEDGER_EMPLOYEE, (page, data) -> {});
        return map;
    }

    private static void fillCustomerDomainTabs(SubLedgerMasterWindow page, SubLedgerData data) {
        if (!(data instanceof com.gsl.testdata.dto.MergedSalesCustomerData cust)) {
            return;
        }
        if (!page.isTabEnabled(SubLedgerTab.SALES)) {
            return;
        }
        var s = cust.getSalesSettings();
        boolean hasDocSettings = cust.getTradeGroup() != null || cust.getSalesTerm() != null
                || cust.getSalesForm() != null || cust.getPriceListName() != null;
        if (!hasDocSettings && s == null) {
            return;
        }
        page.uiStage().tabFill("SALES", () -> {
            StepExecutor.step("Fill Sales Tab Settings", () -> {
                var sales = page.salesTab();
                if (cust.getTradeGroup() != null) sales.selectTradeGroup(cust.getTradeGroup());
                if (cust.getSalesTerm() != null) sales.selectSalesTerm(cust.getSalesTerm());
                if (cust.getSalesForm() != null) sales.selectSalesForm(cust.getSalesForm());
                if (cust.getPriceListName() != null) sales.selectPriceListName(cust.getPriceListName());

                if (s != null) {
                    sales.setAgentDetails(s.getAgentName(), s.getCommissionPct());
                    sales.setCreditSettings(s.getCreditRating(), s.getInvoiceDueDateDays(), s.getInterestChargedPct());
                    String crLimit = s.getCreditLimit() != null ? s.getCreditLimit().toPlainString() : null;
                    String crDays = s.getCreditDays() != null ? String.valueOf(s.getCreditDays()) : null;
                    sales.setCreditVerification(s.getCreditRuleViolation(), crLimit, s.getTolerancePct(), crDays, s.getOverdueAmount());
                    sales.setLogisticsApplicable(s.isLogisticsApplicable());

                    com.gsl.reports.StepSummaryBuffer.record("Sales Tab filled ("
                            + (cust.getTradeGroup() != null ? "TradeGroup=" + cust.getTradeGroup() + ", " : "")
                            + (cust.getSalesTerm() != null ? "Term=" + cust.getSalesTerm() + ", " : "")
                            + (s.getAgentName() != null ? "Agent=" + s.getAgentName() : "Agent=—")
                            + (s.getCommissionPct() != null ? ", Comm=" + s.getCommissionPct() + "%" : "")
                            + ", CreditRule=" + (s.getCreditRuleViolation() != null ? s.getCreditRuleViolation().label() : "None")
                            + (crLimit != null ? ", Limit=" + crLimit + " (±" + s.getTolerancePct() + "%)" : "")
                            + ", OutgoingLogistics=" + s.isLogisticsApplicable()
                            + ")");
                } else {
                    com.gsl.reports.StepSummaryBuffer.record("Sales Tab filled ("
                            + "TradeGroup=" + cust.getTradeGroup()
                            + ", Term=" + cust.getSalesTerm()
                            + (cust.getPriceListName() != null ? ", PriceList=" + cust.getPriceListName() : "")
                            + ")");
                }
            });
        }, UiValidationLevel.SMOKE);
    }

    static SubLedgerDomainFiller forDomain(SubLedgerDomain domain) {
        return REGISTRY.getOrDefault(domain, (page, data) -> {});
    }

    private static void fillVendorDomainTabs(SubLedgerMasterWindow page, SubLedgerData data) {
        if (!(data instanceof MergedProcurementVendorData vnd)) {
            return;
        }

        // 1. Procurement Tab
        if (vnd.getTaxRegion() != null || vnd.getTradeGroup() != null || vnd.getPurchaseTerm() != null) {
            page.uiStage().tabFill("PROCUREMENT", () -> {
                StepExecutor.step("Fill Procurement Tab Settings", () -> {
                    var proc = page.procurementTab();
                    // Document Settings
                    if (vnd.getTaxRegion() != null) proc.selectTaxRegion(vnd.getTaxRegion());
                    if (vnd.getTradeGroup() != null) proc.selectTradeGroup(vnd.getTradeGroup());
                    if (vnd.getPurchaseTerm() != null) proc.selectPurchaseTerm(vnd.getPurchaseTerm());
                    if (vnd.getPurchaseForm() != null) proc.selectPurchaseForm(vnd.getPurchaseForm());
                    if (vnd.getDueDateBasis() != null) proc.selectDueDateBasis(vnd.getDueDateBasis());
                    proc.setAllowConsignment(vnd.isAllowConsignment());

                    // Payment Settings (dependent rule: CASH_DISCOUNT)
                    proc.setCashDiscount(vnd.isAllowCashDiscount(), vnd.getCashDiscountPct(), vnd.getCashDiscountAllowedDays());

                    // Item Settings
                    proc.setRspMarkup(vnd.getRspMarkupPct(), vnd.getRspRoundOff(), vnd.getRspMultiplesOf());
                    proc.setWspMarkup(vnd.getWspMarkupPct(), vnd.getWspRoundOff(), vnd.getWspMultiplesOf());

                    // Price Settings
                    if (vnd.getBasicPriceOption() != null) proc.selectBasicPricePopulation(vnd.getBasicPriceOption());
                    if (vnd.getApplyPct() != null || vnd.getMarkdownOnItem() != null
                            || vnd.getPriceRoundOff() != null || vnd.getPriceMultiplesOf() != null) {
                        proc.setPriceCalculationRule(vnd.getApplyPct(), vnd.getMarkdownOnItem(),
                                vnd.getPriceRoundOff(), vnd.getPriceMultiplesOf());
                    }

                    // Order Settings
                    proc.setOrderSettings(vnd.getPoCurrency(), vnd.getDeliverWithinDays(),
                            vnd.getBufferTimeDays(), vnd.getPoLimitAmount());

                    // Incoming Logistics
                    proc.setLogisticsSettings(vnd.isLogisticsApplicable(), vnd.isGateEntryApplicable(),
                            vnd.isEnableBaleWiseQty());

                    com.gsl.reports.StepSummaryBuffer.record("Procurement Tab filled ("
                            + "TaxRegion=" + vnd.getTaxRegion()
                            + ", TradeGroup=" + vnd.getTradeGroup()
                            + ", Term=" + vnd.getPurchaseTerm()
                            + (vnd.getPoCurrency() != null ? ", Currency=" + vnd.getPoCurrency() : "")
                            + ", CashDisc=" + (vnd.isAllowCashDiscount()
                                    ? "Yes (" + vnd.getCashDiscountPct() + "% / " + vnd.getCashDiscountAllowedDays() + "d)"
                                    : "No")
                            + ", Logistics=" + vnd.isLogisticsApplicable()
                            + ", GateEntry=" + vnd.isGateEntryApplicable()
                            + ", BaleQty=" + vnd.isEnableBaleWiseQty()
                            + ")");
                });
            }, UiValidationLevel.SMOKE);
        }

        // 2. Sales Tab (enabled sections for Vendor clstype='S': Agent, Credit Settings, Credit Verification, Outgoing Logistics)
        if (page.isTabEnabled(SubLedgerTab.SALES) && vnd.getSalesSettings() != null) {
            page.uiStage().tabFill("SALES", () -> {
                StepExecutor.step("Fill Sales Tab Settings", () -> {
                    var sales = page.salesTab();
                    var s = vnd.getSalesSettings();
                    // Document Settings (skipped automatically by Combo.select if disabled for clstype='S')
                    if (s.getTradeGroup() != null) sales.selectTradeGroup(s.getTradeGroup());
                    if (s.getSalesTerm() != null) sales.selectSalesTerm(s.getSalesTerm());
                    if (s.getSalesForm() != null) sales.selectSalesForm(s.getSalesForm());
                    if (s.getDueDateBasis() != null) sales.selectDueDateBasis(s.getDueDateBasis());

                    // Agent Details & Credit Settings
                    sales.setAgentDetails(s.getAgentName(), s.getCommissionPct());
                    sales.setCreditSettings(s.getCreditRating(), s.getInvoiceDueDateDays(), s.getInterestChargedPct());

                    // Credit Verification (dependent on CreditRuleViolationOption)
                    String crLimit = s.getCreditLimit() != null ? s.getCreditLimit().toPlainString() : null;
                    String crDays = s.getCreditDays() != null ? String.valueOf(s.getCreditDays()) : null;
                    sales.setCreditVerification(s.getCreditRuleViolation(), crLimit, s.getTolerancePct(), crDays, s.getOverdueAmount());

                    // Outgoing Logistics
                    sales.setLogisticsApplicable(s.isLogisticsApplicable());

                    com.gsl.reports.StepSummaryBuffer.record("Sales Tab filled ("
                            + (s.getAgentName() != null ? "Agent=" + s.getAgentName() : "Agent=—")
                            + (s.getCommissionPct() != null ? ", Comm=" + s.getCommissionPct() + "%" : "")
                            + ", CreditRule=" + (s.getCreditRuleViolation() != null ? s.getCreditRuleViolation().label() : "None")
                            + (crLimit != null ? ", Limit=" + crLimit + " (±" + s.getTolerancePct() + "%)" : "")
                            + (crDays != null ? ", Overdue=" + crDays + "d / " + s.getOverdueAmount() : "")
                            + ", OutgoingLogistics=" + s.isLogisticsApplicable()
                            + ")");
                });
            }, UiValidationLevel.SMOKE);
        }

        // 3. Production Tab (Manufacturing Settings)
        if (page.isTabEnabled(SubLedgerTab.PRODUCTION) && vnd.getProductionSettings() != null) {
            page.uiStage().tabFill("PRODUCTION", () -> {
                StepExecutor.step("Fill Production Tab Settings", () -> {
                    var p = vnd.getProductionSettings();
                    page.productionTab().setProductionSettings(
                            p.isAllowMfgUnitStockPoint(),
                            p.getMaxOverdueDays(),
                            p.getOverdueAction());

                    com.gsl.reports.StepSummaryBuffer.record("Production Tab filled ("
                            + "MfgUnitStockPoint=" + p.isAllowMfgUnitStockPoint()
                            + ", MaxOverdueDays=" + p.getMaxOverdueDays()
                            + ", OverdueAction=" + (p.getOverdueAction() != null ? p.getOverdueAction().label() : "No Restriction")
                            + ")");
                });
            }, UiValidationLevel.SMOKE);
        }
    }
}
