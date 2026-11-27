package com.gsl.pages.Finance.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerListPageBase;

/**
 * List page for Finance Sub Ledger - Others (Finance -> Setup -> Chart of Accounts -> Sub Ledger - Others).
 * Extends {@link SubLedgerListPageBase} configured for {@link SubLedgerDomain#SUB_LEDGER_OTHER}.
 */
public class SubLedgerOtherListPage extends SubLedgerListPageBase<SubLedgerOtherAdd, SubLedgerOtherListPage> {

    public SubLedgerOtherListPage() {
        super(SubLedgerDomain.SUB_LEDGER_OTHER, SubLedgerOtherAdd::new);
    }
}
