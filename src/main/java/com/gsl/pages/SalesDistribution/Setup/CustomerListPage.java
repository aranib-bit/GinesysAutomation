package com.gsl.pages.SalesDistribution.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerListPageBase;

/**
 * List page for Sales Distribution Customer (Sales &amp; Distribution -> Setup -> Customer).
 * Extends {@link SubLedgerListPageBase} configured for {@link SubLedgerDomain#CUSTOMER}.
 */
public class CustomerListPage extends SubLedgerListPageBase<CustomerAdd, CustomerListPage> {

    public CustomerListPage() {
        super(SubLedgerDomain.CUSTOMER, CustomerAdd::new);
    }
}
