package com.gsl.validation.snapshot.master;

import com.gsl.database.DatabaseManager;
import com.gsl.database.dao.finance.FinSlDao;
import com.gsl.driver.DriverManager;
import com.gsl.enums.SubLedgerDomain;
import com.gsl.model.finance.FinSl;
import com.gsl.testdata.UserCredential;
import com.gsl.utils.dataprovider.source.finance.SupplierUser;
import com.gsl.validation.snapshot.DocumentContext;
import com.gsl.validation.snapshot.VoucherPersistenceMap;
import com.gsl.validation.snapshot.finance.AuditStateSummary;
import org.jdbi.v3.core.Jdbi;

/**
 * Resolves a {@link DocumentContext} for a Sub-Ledger master entity (by {@code slid}),
 * resolving its {@code slcode}, audit-active state, and persistence map.
 * Parallels {@link com.gsl.validation.snapshot.finance.VoucherDocumentContextResolver} for Finance vouchers.
 */
public class SubLedgerDocumentContextResolver {

    /**
     * Resolves the {@link DocumentContext} for an existing Sub-Ledger entity by its {@code slid}.
     */
    public DocumentContext resolve(String slid, SubLedgerDomain domain) {
        Jdbi jdbi = DatabaseManager.getJdbi();
        FinSl row = jdbi.onDemand(FinSlDao.class).findBySlid(slid);
        if (row == null) {
            throw new IllegalStateException("[SubLedgerDocumentContextResolver] finsl row not found for slid='" + slid + "'");
        }
        return resolve(row, domain);
    }

    /**
     * Resolves the {@link DocumentContext} for an existing {@link FinSl} row.
     */
    public DocumentContext resolve(FinSl row, SubLedgerDomain domain) {
        long slcode = row.getSlcode();
        String slid = row.getSlid();

        VoucherPersistenceMap persistenceMap = SubLedgerPersistenceMapFactory.build(domain);
        AuditStateSummary auditState = AuditStateSummary.resolveFor(persistenceMap);

        UserCredential threadUser = DriverManager.getCurrentUser();
        String currentUsername = threadUser != null ? threadUser.username() : SupplierUser.username();

        return DocumentContext.builder()
                .slcode(slcode)
                .slid(slid)
                .subLedgerDomain(domain)
                .currentUser(currentUsername)
                .persistenceMap(persistenceMap)
                .auditActiveTables(auditState.auditActiveTables())
                .auditTriggerDisabledTables(auditState.auditTriggerDisabledTables())
                .build();
    }
}
