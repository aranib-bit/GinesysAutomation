package com.gsl.pages.Procurement.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;

/**
 * Facade page object for the Add Vendor modal window (Procurement -> Setup -> Vendor -> Add).
 * Extends {@link SubLedgerMasterWindow} configured for {@link SubLedgerDomain#VENDOR}.
 */
public class VendorAdd extends SubLedgerMasterWindow {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    public VendorAdd() {
        super(SubLedgerDomain.VENDOR);
    }

    // ── Backward-Compatible Header Setters ────────────────────────────────────

    public VendorAdd setVendorId(String vendorId) {
        setSubLedgerId(vendorId);
        return this;
    }

    public VendorAdd setVendorName(String vendorName) {
        setName(vendorName);
        return this;
    }

    @Override
    public VendorAdd setAlias(String alias) {
        super.setAlias(alias);
        return this;
    }
}
