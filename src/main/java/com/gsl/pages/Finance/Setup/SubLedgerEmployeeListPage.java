package com.gsl.pages.Finance.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerListPageBase;

/**
 * List page for Finance Sub Ledger - Employees (Finance -> Setup -> Chart of Accounts -> Sub Ledger - Employees).
 * Extends {@link SubLedgerListPageBase} configured for {@link SubLedgerDomain#SUB_LEDGER_EMPLOYEE}.
 */
public class SubLedgerEmployeeListPage extends SubLedgerListPageBase<SubLedgerEmployeeAdd, SubLedgerEmployeeListPage> {

    public SubLedgerEmployeeListPage() {
        super(SubLedgerDomain.SUB_LEDGER_EMPLOYEE, SubLedgerEmployeeAdd::new);
    }
}
