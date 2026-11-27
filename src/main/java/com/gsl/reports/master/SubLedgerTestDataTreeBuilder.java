package com.gsl.reports.master;

import com.gsl.enums.FinanceSubTab;
import com.gsl.enums.SubLedgerTab;
import com.gsl.pages.enums.master.CreditRuleViolationOption;
import com.gsl.pages.enums.master.GstCategoryOption;
import com.gsl.pages.enums.master.MarkdownOnItemOption;
import com.gsl.pages.enums.master.OverdueActionOption;
import com.gsl.pages.enums.master.PopulateBasicPriceOption;
import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.enums.master.SubLedgerSectionTitle;
import com.gsl.pages.pagecomponent.Common.subledger.finance.TdsExceptionEntry;
import com.gsl.pages.pagecomponent.Common.subledger.finance.TdsRowEntry;
import com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry;
import com.gsl.reports.TestDataNode;
import com.gsl.reports.TestDataNode.DataRow;
import com.gsl.reports.TestDataNode.DataSourceKind;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.Faker.FakerContext;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerScenarioType;

import java.util.ArrayList;
import java.util.List;

/**
 * Domain adapter building a hierarchical {@link TestDataNode} tree mirroring the Sub-Ledger UI tabs/sections
 * ({@code TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md} §§2.2–2.3).
 */
public final class SubLedgerTestDataTreeBuilder {

    private static final int MAX_GRID_ROWS = 10;

    private SubLedgerTestDataTreeBuilder() {}

    public static List<TestDataNode> build(SubLedgerData data, String tcId, String dataSourceMode) {
        List<TestDataNode> tabs = new ArrayList<>();
        DataSourceKind primarySrc = resolvePrimarySource(dataSourceMode);

        // 1. Identity (always open)
        List<DataRow> idRows = new ArrayList<>();
        SubLedgerScenarioType<?, ?, ?> st = data.getScenarioType();
        if (st != null) {
            addRow(idRows, "Scenario", ((Enum<?>) st).name(), DataSourceKind.DEFAULT);
            addRow(idRows, "Kind / Coverage", st.kind().name() + " / " + st.coverage().name(), DataSourceKind.DEFAULT);
        }
        addRow(idRows, "TestCase ID", tcId, DataSourceKind.DEFAULT);
        addRow(idRows, "Domain", data.getDomain() != null ? data.getDomain().getDisplayName() : "Sub-Ledger", DataSourceKind.DEFAULT);
        addRow(idRows, "Data Source", dataSourceMode != null ? dataSourceMode : "DB", DataSourceKind.DEFAULT);
        addRow(idRows, "Faker Region", FakerContext.current().region().name(), DataSourceKind.GENERATED);
        addRow(idRows, data.getDomain().getIdFieldLabel(), data.getSubLedgerId(), DataSourceKind.GENERATED);
        addRow(idRows, SubLedgerFieldLabel.NAME.label(), data.getSubLedgerName(), primarySrc);
        addRow(idRows, SubLedgerFieldLabel.ALIAS.label(), data.getAlias(), DataSourceKind.GENERATED);
        tabs.add(TestDataNode.leaf("Identity", idRows.size() + " set", idRows, true));

        // 2. General Tab (open)
        tabs.add(buildGeneralTab(data, primarySrc));

        // 3. Domain-specific tabs (Vendor: Procurement, Sales, Production; Customer: Sales)
        if (data instanceof MergedProcurementVendorData vnd) {
            TestDataNode proc = buildProcurementTab(vnd, primarySrc);
            if (!proc.isEmpty()) tabs.add(proc);

            TestDataNode sales = buildSalesTab(vnd, primarySrc);
            if (!sales.isEmpty()) tabs.add(sales);

            TestDataNode prod = buildProductionTab(vnd, primarySrc);
            if (!prod.isEmpty()) tabs.add(prod);
        } else if (data instanceof com.gsl.testdata.dto.MergedSalesCustomerData cust) {
            TestDataNode sales = buildCustomerSalesTab(cust, primarySrc);
            if (!sales.isEmpty()) tabs.add(sales);
        }

        // 4. Finance Tab (collapsed)
        TestDataNode finance = buildFinanceTab(data, primarySrc);
        if (!finance.isEmpty()) tabs.add(finance);

        return tabs;
    }

    private static TestDataNode buildGeneralTab(SubLedgerData data, DataSourceKind src) {
        List<TestDataNode> sections = new ArrayList<>();

        List<DataRow> info = new ArrayList<>();
        addRow(info, SubLedgerFieldLabel.PRODUCT_TYPE.label(), data.getProductType(), src);
        addRow(info, SubLedgerFieldLabel.BRAND_NAME.label(), data.getBrandName(), src);
        addRow(info, SubLedgerFieldLabel.DIRECTOR_OWNER_NAME.label(), data.getDirectorOwnerName(), src);
        if (!info.isEmpty()) sections.add(TestDataNode.leaf("Information", info.size() + " set", info, true));

        List<DataRow> cls = new ArrayList<>();
        addRow(cls, SubLedgerFieldLabel.CLASS_NAME.label(), data.getClassName(), DataSourceKind.DB);
        addRow(cls, SubLedgerFieldLabel.AR_LEDGER.label(), data.getArApLedger(), DataSourceKind.DB);
        addRow(cls, SubLedgerFieldLabel.TRANSPORTER_NAME.label(), data.getTransporterName(), DataSourceKind.DB);
        if (data instanceof com.gsl.testdata.dto.MergedSalesCustomerData cust) {
            addRow(cls, SubLedgerFieldLabel.MODE_OF_OPERATIONS.label(), cust.getModeOfOperations(), DataSourceKind.DEFAULT);
        } else if (data instanceof com.gsl.testdata.dto.MergedSalesChannelData ch) {
            addRow(cls, "Is Marketplace", String.valueOf(ch.isMarketplace()), DataSourceKind.DEFAULT);
            addRow(cls, SubLedgerFieldLabel.MARKETPLACE_CHANNEL_CODE.label(), ch.getMarketplaceChannelCode(), src);
            addRow(cls, "Recalculate Tax", String.valueOf(ch.isRecalculateTax()), DataSourceKind.DEFAULT);
        } else if (data instanceof com.gsl.testdata.dto.MergedSubLedgerOtherData slo) {
            addRow(cls, SubLedgerFieldLabel.CHEQUE_LABEL.label(), slo.getChequeLabel(), src);
            addRow(cls, SubLedgerFieldLabel.MARKETPLACE_CHANNEL_CODE.label(), slo.getMarketplaceChannelCode(), src);
        } else if (data instanceof com.gsl.testdata.dto.MergedSubLedgerEmployeeData sle) {
            addRow(cls, SubLedgerFieldLabel.CHEQUE_LABEL.label(), sle.getChequeLabel(), src);
        }
        addRow(cls, SubLedgerFieldLabel.REMARKS.label(), data.getRemarks(), src);
        if (!cls.isEmpty()) sections.add(TestDataNode.leaf("General", cls.size() + " set", cls, true));

        List<DataRow> billing = new ArrayList<>();
        addRow(billing, SubLedgerFieldLabel.CONTACT_PERSON.label(), data.getContactPerson(), src);
        addRow(billing, SubLedgerFieldLabel.MOBILE_NUMBER.label(), data.getMobileNo(), src);
        addRow(billing, SubLedgerFieldLabel.ADDRESS.label(), data.getAddress(), src);
        addRow(billing, SubLedgerFieldLabel.CITY.label(), data.getCity(), DataSourceKind.DB);
        addRow(billing, SubLedgerFieldLabel.PINCODE.label(), data.getPincode(), src);
        addRow(billing, SubLedgerFieldLabel.OFFICE_NO_1.label(), data.getOfficeNo1(), src);
        addRow(billing, SubLedgerFieldLabel.OFFICE_NO_2.label(), data.getOfficeNo2(), src);
        addRow(billing, SubLedgerFieldLabel.OFFICE_NO_3.label(), data.getOfficeNo3(), src);
        addRow(billing, SubLedgerFieldLabel.RESIDENCE_NO.label(), data.getResidenceNo(), src);
        addRow(billing, SubLedgerFieldLabel.FAX_NO.label(), data.getFaxNo(), src);
        addRow(billing, SubLedgerFieldLabel.EMAIL.label(), data.getEmail(), src);
        addRow(billing, SubLedgerFieldLabel.ALTERNATIVE_EMAIL.label(), data.getAlternativeEmail(), src);
        addRow(billing, SubLedgerFieldLabel.WEBSITE.label(), data.getWebsite(), src);
        if (!billing.isEmpty()) sections.add(TestDataNode.leaf(SubLedgerSectionTitle.BILLING_DETAILS.label(), billing.size() + " set", billing, false));

        List<DataRow> shipping = new ArrayList<>();
        addRow(shipping, SubLedgerFieldLabel.SAME_AS_BILLING.label(), String.valueOf(data.isShippingSameAsBilling()), DataSourceKind.DEFAULT);
        sections.add(TestDataNode.leaf(SubLedgerSectionTitle.SHIPPING_DETAILS.label(), "1 set", shipping, false));

        return TestDataNode.group(SubLedgerTab.GENERAL.label(), sections.size() + " sections", sections, true);
    }

    private static TestDataNode buildProcurementTab(MergedProcurementVendorData vnd, DataSourceKind src) {
        if (vnd.getProcurementSettings() == null) {
            return TestDataNode.group(SubLedgerTab.PROCUREMENT.label(), "", List.of(), false);
        }
        var p = vnd.getProcurementSettings();
        int defaults = 0;
        List<TestDataNode> sections = new ArrayList<>();

        List<DataRow> doc = new ArrayList<>();
        addRow(doc, SubLedgerFieldLabel.TAX_REGION.label(), p.getTaxRegion(), DataSourceKind.DB);
        addRow(doc, SubLedgerFieldLabel.TRADE_GROUP.label(), p.getTradeGroup(), DataSourceKind.DB);
        addRow(doc, SubLedgerFieldLabel.PURCHASE_TERM.label(), p.getPurchaseTerm(), DataSourceKind.DB);
        addRow(doc, SubLedgerFieldLabel.PURCHASE_FORM.label(), p.getPurchaseForm(), DataSourceKind.DEFAULT);
        addRow(doc, SubLedgerFieldLabel.DUE_DATE_BASIS_ON.label(), p.getDueDateBasis(), DataSourceKind.DEFAULT);
        addRow(doc, SubLedgerFieldLabel.ALLOW_CONSIGNMENT_PURCHASE.label(), String.valueOf(p.isAllowConsignment()), src);
        sections.add(TestDataNode.leaf(SubLedgerSectionTitle.DOCUMENT_SETTINGS.label(), doc.size() + " set", doc, false));

        List<DataRow> pay = new ArrayList<>();
        addRow(pay, SubLedgerFieldLabel.ALLOW_CASH_DISCOUNT.label(), String.valueOf(p.isAllowCashDiscount()), src);
        if (p.isAllowCashDiscount()) {
            addRow(pay, SubLedgerFieldLabel.DISCOUNT_PCT.label(), p.getCashDiscountPct(), src);
            addRow(pay, SubLedgerFieldLabel.ALLOWED_DAYS.label(), p.getCashDiscountAllowedDays(), src);
        }
        sections.add(TestDataNode.leaf(SubLedgerSectionTitle.PAYMENT_SETTINGS.label(), pay.size() + " set", pay, false));

        List<DataRow> price = new ArrayList<>();
        if (p.getBasicPriceOption() != null) {
            addRow(price, SubLedgerFieldLabel.POPULATE_ITEM_BASIC_PRICE.label(), p.getBasicPriceOption(), DataSourceKind.DEFAULT);
        } else {
            defaults++;
            addRow(price, SubLedgerFieldLabel.POPULATE_ITEM_BASIC_PRICE.label(), PopulateBasicPriceOption.AS_PER_BELOW_DEFINITION.label(), DataSourceKind.DEFAULT);
        }
        addRow(price, SubLedgerFieldLabel.APPLY.label(), p.getApplyPct(), src);
        addRow(price, SubLedgerFieldLabel.MARKDOWN_ON_ITEM.label(),
                p.getMarkdownOnItem() != null ? p.getMarkdownOnItem() : MarkdownOnItemOption.RSP.label(),
                p.getMarkdownOnItem() != null ? src : DataSourceKind.DEFAULT);
        sections.add(TestDataNode.leaf(SubLedgerSectionTitle.PRICE_SETTINGS.label(), price.size() + " set", price, false));

        List<DataRow> order = new ArrayList<>();
        addRow(order, SubLedgerFieldLabel.PO_BOOKING_CURRENCY.label(), p.getPoCurrency(), DataSourceKind.DB);
        addRow(order, SubLedgerFieldLabel.DELIVER_ORDER_WITHIN.label(), p.getDeliverWithinDays(), src);
        addRow(order, SubLedgerFieldLabel.BUFFER_TIME_ALLOWED.label(), p.getBufferTimeDays(), src);
        addRow(order, SubLedgerFieldLabel.PO_LIMIT.label(), p.getPoLimitAmount(), src);
        sections.add(TestDataNode.leaf(SubLedgerSectionTitle.ORDER_SETTINGS.label(), order.size() + " set", order, false));

        List<DataRow> log = new ArrayList<>();
        addRow(log, SubLedgerFieldLabel.LOGISTICS_APPLICABLE.label(), String.valueOf(p.isLogisticsApplicable()), src);
        addRow(log, SubLedgerFieldLabel.GATE_ENTRY_APPLICABLE.label(), String.valueOf(p.isGateEntryApplicable()), src);
        addRow(log, SubLedgerFieldLabel.ENABLE_BALE_WISE_QTY.label(), String.valueOf(p.isEnableBaleWiseQty()), src);
        sections.add(TestDataNode.leaf(SubLedgerSectionTitle.INCOMING_LOGISTICS.label(), log.size() + " set", log, false));

        String summary = sections.size() + " sections, " + defaults + " default";
        return TestDataNode.group(SubLedgerTab.PROCUREMENT.label(), summary, sections, false);
    }

    private static TestDataNode buildSalesTab(MergedProcurementVendorData vnd, DataSourceKind src) {
        if (vnd.getSalesSettings() == null) {
            return TestDataNode.group(SubLedgerTab.SALES.label(), "", List.of(), false);
        }
        var s = vnd.getSalesSettings();
        List<DataRow> rows = new ArrayList<>();
        addRow(rows, SubLedgerFieldLabel.AGENT_NAME.label(), s.getAgentName(), DataSourceKind.DB);
        addRow(rows, SubLedgerFieldLabel.COMMISSION.label(), s.getCommissionPct(), src);
        addRow(rows, SubLedgerFieldLabel.CREDIT_RATING.label(), s.getCreditRating(), DataSourceKind.DB);
        addRow(rows, SubLedgerFieldLabel.INVOICE_DUE_DATE.label(), s.getInvoiceDueDateDays(), src);
        addRow(rows, SubLedgerFieldLabel.INTEREST_CHARGED.label(), s.getInterestChargedPct(), src);
        CreditRuleViolationOption cr = s.getCreditRuleViolation() != null ? s.getCreditRuleViolation() : CreditRuleViolationOption.NONE;
        addRow(rows, SubLedgerFieldLabel.CREDIT_RULE_VIOLATION.label(), cr.label(), s.getCreditRuleViolation() != null ? src : DataSourceKind.DEFAULT);
        if (cr.isCreditLimitEnabled()) {
            addRow(rows, SubLedgerFieldLabel.INVOICE_CREDIT_LIMIT.label(), s.getCreditLimit() != null ? s.getCreditLimit().toPlainString() : null, src);
            addRow(rows, SubLedgerFieldLabel.TOLERANCE.label(), s.getTolerancePct(), src);
        }
        if (cr.isOverdueEnabled()) {
            addRow(rows, SubLedgerFieldLabel.OVERDUE_DAYS.label(), s.getCreditDays() != null ? String.valueOf(s.getCreditDays()) : null, src);
            addRow(rows, SubLedgerFieldLabel.OVERDUE_AMOUNT.label(), s.getOverdueAmount(), src);
        }
        addRow(rows, SubLedgerFieldLabel.LOGISTICS_APPLICABLE.label(), String.valueOf(s.isLogisticsApplicable()), src);
        return TestDataNode.leaf(SubLedgerTab.SALES.label(), rows.size() + " set", rows, false);
    }

    private static TestDataNode buildCustomerSalesTab(com.gsl.testdata.dto.MergedSalesCustomerData cust, DataSourceKind src) {
        List<DataRow> rows = new ArrayList<>();
        addRow(rows, SubLedgerFieldLabel.TRADE_GROUP.label(), cust.getTradeGroup(), DataSourceKind.DB);
        addRow(rows, SubLedgerFieldLabel.SALES_TERM.label(), cust.getSalesTerm(), DataSourceKind.DB);
        addRow(rows, SubLedgerFieldLabel.SALES_FORM.label(), cust.getSalesForm(), src);
        addRow(rows, "Price List Name", cust.getPriceListName(), DataSourceKind.DB);
        if (cust.getSalesSettings() != null) {
            var s = cust.getSalesSettings();
            addRow(rows, SubLedgerFieldLabel.AGENT_NAME.label(), s.getAgentName(), DataSourceKind.DB);
            addRow(rows, SubLedgerFieldLabel.COMMISSION.label(), s.getCommissionPct(), src);
            addRow(rows, SubLedgerFieldLabel.CREDIT_RATING.label(), s.getCreditRating(), DataSourceKind.DB);
            addRow(rows, SubLedgerFieldLabel.CREDIT_RULE_VIOLATION.label(),
                    s.getCreditRuleViolation() != null ? s.getCreditRuleViolation().label() : null, src);
            if (s.getCreditLimit() != null) addRow(rows, SubLedgerFieldLabel.INVOICE_CREDIT_LIMIT.label(), s.getCreditLimit().toPlainString(), src);
            addRow(rows, SubLedgerFieldLabel.LOGISTICS_APPLICABLE.label(), String.valueOf(s.isLogisticsApplicable()), src);
        }
        return TestDataNode.leaf(SubLedgerTab.SALES.label(), rows.size() + " set", rows, false);
    }

    private static TestDataNode buildProductionTab(MergedProcurementVendorData vnd, DataSourceKind src) {
        if (vnd.getProductionSettings() == null) {
            return TestDataNode.group(SubLedgerTab.PRODUCTION.label(), "", List.of(), false);
        }
        var pr = vnd.getProductionSettings();
        List<DataRow> rows = new ArrayList<>();
        addRow(rows, SubLedgerFieldLabel.ALLOW_MFG_UNIT_STOCKPOINT.label(), String.valueOf(pr.isAllowMfgUnitStockPoint()), src);
        addRow(rows, SubLedgerFieldLabel.MAX_OVERDUE_DAYS.label(), pr.getMaxOverdueDays(), src);
        OverdueActionOption oa = pr.getOverdueAction() != null ? pr.getOverdueAction() : OverdueActionOption.NO_RESTRICTION;
        addRow(rows, SubLedgerFieldLabel.OVERDUE_ACTION.label(), oa.label(), DataSourceKind.DEFAULT);
        return TestDataNode.leaf(SubLedgerTab.PRODUCTION.label(), rows.size() + " set", rows, false);
    }

    private static TestDataNode buildFinanceTab(SubLedgerData data, DataSourceKind src) {
        List<TestDataNode> subTabs = new ArrayList<>();

        List<DataRow> stat = new ArrayList<>();
        addRow(stat, SubLedgerFieldLabel.PAN_NO.label(), data.getPanNo(), src);
        addRow(stat, SubLedgerFieldLabel.CIN_NO.label(), data.getCinNo(), src);
        addRow(stat, SubLedgerFieldLabel.GST_CATEGORY.label(),
                data.getGstCategory() != null ? data.getGstCategory() : GstCategoryOption.UNREGISTERED.label(),
                data.getGstCategory() != null ? src : DataSourceKind.DEFAULT);
        addRow(stat, SubLedgerFieldLabel.GST_IDENTIFICATION_NO.label(), data.getGstinNo(), src);
        addRow(stat, SubLedgerFieldLabel.VAT_NO.label(), data.getVatNo(), src);
        addRow(stat, SubLedgerFieldLabel.VAT_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), data.getVatDate(), src);
        addRow(stat, SubLedgerFieldLabel.CST_NO.label(), data.getCstNo(), src);
        addRow(stat, SubLedgerFieldLabel.CST_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), data.getCstDate(), src);
        addRow(stat, SubLedgerFieldLabel.EXCISE_NO.label(), data.getExciseNo(), src);
        addRow(stat, SubLedgerFieldLabel.EXCISE_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), data.getExciseDate(), src);
        addRow(stat, SubLedgerFieldLabel.SERVICE_TAX_NO.label(), data.getServiceTaxNo(), src);
        addRow(stat, SubLedgerFieldLabel.SERVICE_TAX_NO.label() + " " + SubLedgerFieldLabel.DATED.label(), data.getServiceTaxDate(), src);
        addRow(stat, SubLedgerFieldLabel.SSI_NO.label(), data.getSsiNo(), src);
        addRow(stat, SubLedgerFieldLabel.MICRO_SMALL_ESTD_NO.label(), data.getMicroSmallEstdNo(), src);
        addRow(stat, SubLedgerFieldLabel.BANK_NAME.label(), data.getBankName(), src);
        addRow(stat, SubLedgerFieldLabel.ACCOUNT_NO.label(), data.getBankAccountNo(), src);
        addRow(stat, SubLedgerFieldLabel.IFSC_CODE.label(), data.getBankIfscCode(), src);
        if (!stat.isEmpty()) subTabs.add(TestDataNode.leaf(FinanceSubTab.STATUTORY.label(), stat.size() + " set", stat, false));

        List<DataRow> ledgers = new ArrayList<>();
        addRow(ledgers, SubLedgerFieldLabel.PURCHASE_LEDGER.label(), data.getPurchaseLedger(), DataSourceKind.DB);
        addRow(ledgers, SubLedgerFieldLabel.PURCHASE_RETURN_LEDGER.label(), data.getPurchaseReturnLedger(), DataSourceKind.DB);
        if (!ledgers.isEmpty()) subTabs.add(TestDataNode.leaf(FinanceSubTab.LEDGERS.label(), ledgers.size() + " set", ledgers, false));

        if (data.getTransactLedgers() != null && !data.getTransactLedgers().isEmpty()) {
            List<DataRow> glRows = new ArrayList<>();
            int idx = 1;
            for (TransactLedgerEntry e : data.getTransactLedgers()) {
                if (idx > MAX_GRID_ROWS) {
                    glRows.add(new DataRow("…", "+" + (data.getTransactLedgers().size() - MAX_GRID_ROWS) + " more", DataSourceKind.DB));
                    break;
                }
                String sites = e.applicableSites() != null && !e.applicableSites().isEmpty()
                        ? String.join(", ", e.applicableSites()) : "(none)";
                glRows.add(new DataRow("Row " + idx++, e.ledgerName() + " → Sites: " + sites, DataSourceKind.DB));
            }
            subTabs.add(TestDataNode.leaf(FinanceSubTab.GENERAL_LEDGER.label(), data.getTransactLedgers().size() + " rows", glRows, false));
        }

        if (data.isTdsApplicable()) {
            List<DataRow> tdsRows = new ArrayList<>();
            addRow(tdsRows, SubLedgerFieldLabel.TDS_APPLICABLE.label(), "Yes", src);
            addRow(tdsRows, SubLedgerFieldLabel.SPECIFY_TDS_SOURCE.label(), data.getTdsSource(), DataSourceKind.DB);
            if (data.getTdsRows() != null) {
                int idx = 1;
                for (TdsRowEntry r : data.getTdsRows()) {
                    String ex = "";
                    if (r.exceptions() != null && !r.exceptions().isEmpty()) {
                        TdsExceptionEntry first = r.exceptions().get(0);
                        ex = " [Ex: " + first.dateFrom() + "–" + first.dateTo() + ", Limit " + first.maxLimit() + ", Rate " + first.rate() + "%]";
                    }
                    tdsRows.add(new DataRow("TDS Row " + idx++, r.organizationUnit() + " | " + r.tdsName() + " (" + r.section() + ")" + ex, DataSourceKind.DB));
                }
            }
            subTabs.add(TestDataNode.leaf(FinanceSubTab.TDS.label(), tdsRows.size() + " set", tdsRows, false));
        }

        return TestDataNode.group(SubLedgerTab.FINANCE.label(), subTabs.size() + " sub-tabs", subTabs, false);
    }

    private static void addRow(List<DataRow> rows, String field, String value, DataSourceKind src) {
        if (value != null && !value.isBlank()) {
            rows.add(new DataRow(field, value, src));
        }
    }

    private static DataSourceKind resolvePrimarySource(String mode) {
        if (mode == null) return DataSourceKind.GENERATED;
        return switch (mode.trim().toUpperCase()) {
            case "EXCEL" -> DataSourceKind.EXCEL;
            case "API" -> DataSourceKind.API;
            default -> DataSourceKind.GENERATED;
        };
    }
}
