package com.gsl.reports.master;

import com.gsl.model.finance.FinSl;
import com.gsl.reports.contract.TestResultsAccumulator;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.validation.snapshot.finance.AuditStateSummary;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ThreadLocal accumulator for Sub-Ledger (Vendor, Customer, Others, Employees) Actual Results data.
 * Parallels {@link com.gsl.reports.ActualResultsHolder} in Finance.
 */
@Data
public final class SubLedgerActualResultsHolder implements TestResultsAccumulator {

    private SubLedgerData testData;
    private String slid;
    private FinSl header;                  // deposited from finsl after DB validation
    private int finslRowCount = -1;        // -1 = not reached, 0 = negative, 1 = positive
    private LocalDateTime saveStartTime;
    private Long creationDtDelaySeconds;
    private Long creationDtToleranceSeconds;
    private LocalDateTime transactionDate;
    private boolean negativeScenario;
    private String negativeExpectedMessage;
    private String negativeActualMessage;
    private boolean childTablesVerified;
    private boolean domainSettingsVerified;
    private boolean auditVerified;
    private String auditTable;
    private String auditAction;
    private String auditActionSubtype;
    private Long auditTransactionId;
    private AuditStateSummary auditState;

    private static final ThreadLocal<SubLedgerActualResultsHolder> HOLDER =
            ThreadLocal.withInitial(SubLedgerActualResultsHolder::new);

    public static SubLedgerActualResultsHolder get() {
        return HOLDER.get();
    }

    @Override
    public void resetAccumulator() {
        HOLDER.remove();
    }
}
