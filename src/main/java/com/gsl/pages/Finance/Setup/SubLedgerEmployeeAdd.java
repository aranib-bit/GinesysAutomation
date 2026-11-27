package com.gsl.pages.Finance.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;

/**
 * Facade page object for Add Sub Ledger - Employees modal window
 * (Finance -> Setup -> Chart of Accounts -> Sub Ledger - Employees).
 * Extends {@link SubLedgerMasterWindow} configured for {@link SubLedgerDomain#SUB_LEDGER_EMPLOYEE}.
 */
public class SubLedgerEmployeeAdd extends SubLedgerMasterWindow {

    public SubLedgerEmployeeAdd() {
        super(SubLedgerDomain.SUB_LEDGER_EMPLOYEE);
    }

    public SubLedgerEmployeeAdd setEmployeeId(String employeeId) {
        setSubLedgerId(employeeId);
        return this;
    }

    public SubLedgerEmployeeAdd setEmployeeName(String employeeName) {
        setName(employeeName);
        return this;
    }
}
