package com.gsl.pages.pagecomponent.Common.subledger.finance;

import java.util.List;

/**
 * Data model for a row in "Allow to Transact with these Ledgers"
 * and its assigned sites in "Applicable Sites".
 */
public record TransactLedgerEntry(
        String ledgerName,
        boolean extinct,
        List<String> applicableSites
) {
    public static TransactLedgerEntry of(String ledgerName) {
        return new TransactLedgerEntry(ledgerName, false, List.of());
    }

    public static TransactLedgerEntry of(String ledgerName, List<String> sites) {
        return new TransactLedgerEntry(ledgerName, false, sites);
    }
}
