package com.gsl.pages.Procurement.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerListPageBase;

/**
 * List page for Procurement Setup Vendor (Procurement -> Setup -> Vendor).
 * Extends {@link SubLedgerListPageBase} configured for {@link SubLedgerDomain#VENDOR}.
 * URL route: #vendor
 */
public class VendorListPage extends SubLedgerListPageBase<VendorAdd, VendorListPage> {

    public VendorListPage() {
        super(SubLedgerDomain.VENDOR, VendorAdd::new);
    }
}
