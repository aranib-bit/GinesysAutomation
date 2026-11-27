package com.gsl.pages.SalesDistribution.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;

/**
 * Facade page object for Add Customer modal window (Sales &amp; Distribution -> Setup -> Customer -> Add).
 * Extends {@link SubLedgerMasterWindow} configured for {@link SubLedgerDomain#CUSTOMER}.
 */
public class CustomerAdd extends SubLedgerMasterWindow {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    public CustomerAdd() {
        super(SubLedgerDomain.CUSTOMER);
    }

    // ── Header Setters ────────────────────────────────────────────────────────

    public CustomerAdd setCustomerId(String customerId) {
        setSubLedgerId(customerId);
        return this;
    }

    public CustomerAdd setCustomerName(String customerName) {
        setName(customerName);
        return this;
    }

    @Override
    public CustomerAdd setAlias(String alias) {
        super.setAlias(alias);
        return this;
    }
}
