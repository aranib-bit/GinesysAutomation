package com.gsl.validation.snapshot.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.validation.snapshot.ChangeExpectation;
import com.gsl.validation.snapshot.ColumnRule;
import com.gsl.validation.snapshot.DocumentContext;
import com.gsl.validation.snapshot.RowMatchStrategy;
import com.gsl.validation.snapshot.TableRule;
import com.gsl.validation.snapshot.VoucherPersistenceMap;

import java.util.List;

/**
 * Builds the {@link VoucherPersistenceMap} for any Sub-Ledger master domain (Vendor, Customer,
 * Sub Ledger Others, Sub Ledger Employees).
 *
 * <p>Maps the base table {@code finsl} and its audit shadow {@code aud2_finsl}, mirroring
 * {@link com.gsl.validation.snapshot.finance.VoucherPersistenceMapFactory} for Finance vouchers.
 */
public final class SubLedgerPersistenceMapFactory {

    private SubLedgerPersistenceMapFactory() {}

    /**
     * Assembles the {@link VoucherPersistenceMap} for the specified {@link SubLedgerDomain}.
     */
    public static VoucherPersistenceMap build(SubLedgerDomain domain) {
        TableRule finsl = finsl(domain);
        TableRule aud2Finsl = auditTable("aud2_finsl", finsl);

        return new VoucherPersistenceMap(List.of(finsl, aud2Finsl));
    }

    /**
     * {@code finsl} — Sub-Ledger Master table. Key {@code [slid]}, scoped by {@code slcode}.
     */
    private static TableRule finsl(SubLedgerDomain domain) {
        var builder = TableRule.builder()
                .tableName("finsl")
                .businessKeyColumn("slid")
                .fkColumn("slcode")
                .fkValueResolver(DocumentContext::getSlcode)
                .rowMatchStrategy(RowMatchStrategy.BY_KEY)
                .defaultRule(ChangeExpectation.MUST_NOT_CHANGE)
                .columnRule(ColumnRule.mandatoryNotNull("slcode"))
                .columnRule(ColumnRule.mandatoryNotNull("slid"))
                .columnRule(ColumnRule.mandatoryNotNull("slname"))
                .columnRule(ColumnRule.mandatoryNotNull("clscode"));
        if (domain != SubLedgerDomain.SUB_LEDGER_OTHER && domain != SubLedgerDomain.SUB_LEDGER_EMPLOYEE) {
            builder.columnRule(ColumnRule.mandatoryNotNull("glcode"));
        }
        return builder.columnRule(ColumnRule.mandatoryNotNull("ext")).build();
    }

    /**
     * One {@code aud2_<table>} audit-shadow table — participates only when {@code baseTable} is
     * currently audit-active (per {@link com.gsl.validation.snapshot.finance.Aud2AuditStateResolver})
     * and its paired data table itself participates for this entity.
     */
    private static TableRule auditTable(String auditTableName, TableRule dataTableRule) {
        String baseTable = dataTableRule.getTableName();
        return TableRule.builder()
                .tableName(auditTableName)
                .participationCondition(ctx -> ctx.getAuditActiveTables().contains(baseTable)
                        && dataTableRule.participates(ctx))
                .defaultRule(ChangeExpectation.INSERT)
                .build();
    }
}
