package com.gsl.pages.Finance.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;

/**
 * Facade page object for Add Sub Ledger - Others modal window
 * (Finance -> Setup -> Chart of Accounts -> Sub Ledger - Others).
 * Extends {@link SubLedgerMasterWindow} configured for {@link SubLedgerDomain#SUB_LEDGER_OTHER}.
 */
public class SubLedgerOtherAdd extends SubLedgerMasterWindow {

    public SubLedgerOtherAdd() {
        super(SubLedgerDomain.SUB_LEDGER_OTHER);
    }

    public SubLedgerOtherAdd setSubLedgerOtherId(String id) {
        setSubLedgerId(id);
        return this;
    }

    public SubLedgerOtherAdd setSubLedgerOtherName(String name) {
        setName(name);
        return this;
    }
}
