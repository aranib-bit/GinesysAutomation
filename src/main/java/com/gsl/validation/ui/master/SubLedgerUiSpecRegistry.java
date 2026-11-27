package com.gsl.validation.ui.master;

import com.gsl.enums.SubLedgerDomain;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registry mapping {@link SubLedgerDomain} to its corresponding {@link SubLedgerUiSpec}.
 * Decouples {@code SubLedgerMasterWindow} from domain-specific spec subclasses (VR-07).
 */
public final class SubLedgerUiSpecRegistry {

    private static final Map<SubLedgerDomain, SubLedgerUiSpec> SPECS = new EnumMap<>(SubLedgerDomain.class);

    static {
        SPECS.put(SubLedgerDomain.VENDOR, VendorUiSpec.get());
        SPECS.put(SubLedgerDomain.CUSTOMER, new GenericSubLedgerUiSpec(SubLedgerDomain.CUSTOMER));
        SPECS.put(SubLedgerDomain.CHANNEL, new GenericSubLedgerUiSpec(SubLedgerDomain.CHANNEL));
        SPECS.put(SubLedgerDomain.SUB_LEDGER_OTHER, new GenericSubLedgerUiSpec(SubLedgerDomain.SUB_LEDGER_OTHER));
        SPECS.put(SubLedgerDomain.SUB_LEDGER_EMPLOYEE, new GenericSubLedgerUiSpec(SubLedgerDomain.SUB_LEDGER_EMPLOYEE));
    }

    private SubLedgerUiSpecRegistry() {}

    public static SubLedgerUiSpec getSpecFor(SubLedgerDomain domain) {
        SubLedgerUiSpec spec = SPECS.get(domain);
        if (spec == null) {
            throw new IllegalArgumentException("No SubLedgerUiSpec registered for domain: " + domain);
        }
        return spec;
    }
}
