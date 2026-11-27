package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.FinanceSubTab;
import com.gsl.enums.SubLedgerTab;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Layout specification defining which tabs and sub-tabs are active for a specific
 * Sub-Ledger domain master form.
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 5.1.
 */
public record SubLedgerLayout(
        Set<SubLedgerTab> tabs,
        Set<FinanceSubTab> financeSubTabs) {

    public static SubLedgerLayout of(Set<SubLedgerTab> tabs, Set<FinanceSubTab> financeSubTabs) {
        return new SubLedgerLayout(
                Collections.unmodifiableSet(EnumSet.copyOf(tabs)),
                Collections.unmodifiableSet(EnumSet.copyOf(financeSubTabs)));
    }

    public static SubLedgerLayout vendorLayout() {
        return of(
                EnumSet.allOf(SubLedgerTab.class),
                EnumSet.allOf(FinanceSubTab.class));
    }

    public static SubLedgerLayout customerLayout() {
        return of(
                EnumSet.of(SubLedgerTab.GENERAL, SubLedgerTab.SALES, SubLedgerTab.FINANCE, SubLedgerTab.USER_DEFINED_FIELDS),
                EnumSet.of(FinanceSubTab.STATUTORY, FinanceSubTab.LEDGERS, FinanceSubTab.GENERAL_LEDGER, FinanceSubTab.TDS));
    }

    public static SubLedgerLayout subLedgerOtherLayout() {
        return of(
                EnumSet.of(SubLedgerTab.GENERAL, SubLedgerTab.FINANCE, SubLedgerTab.USER_DEFINED_FIELDS),
                EnumSet.of(FinanceSubTab.GENERAL_LEDGER, FinanceSubTab.TDS));
    }

    public static SubLedgerLayout subLedgerEmployeeLayout() {
        return subLedgerOtherLayout();
    }

    public static SubLedgerLayout channelLayout() {
        return of(
                EnumSet.of(SubLedgerTab.GENERAL, SubLedgerTab.FINANCE, SubLedgerTab.USER_DEFINED_FIELDS),
                EnumSet.of(FinanceSubTab.STATUTORY, FinanceSubTab.GENERAL_LEDGER, FinanceSubTab.LEDGERS));
    }

    public static SubLedgerLayout defaultLayout() {
        return vendorLayout();
    }

    public boolean hasTab(SubLedgerTab tab) {
        return tabs != null && tabs.contains(tab);
    }

    public boolean hasFinanceSubTab(FinanceSubTab subTab) {
        return financeSubTabs != null && financeSubTabs.contains(subTab);
    }
}
