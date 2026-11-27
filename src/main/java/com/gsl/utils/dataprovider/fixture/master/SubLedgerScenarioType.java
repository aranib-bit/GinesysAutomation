package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;
import com.gsl.testdata.InvocationData;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.dataprovider.fixture.ScenarioMeta;

import java.util.Set;

/**
 * Common contract every Sub-Ledger domain's "ScenarioType" enum must implement.
 * Extends {@link ScenarioMeta} to carry scenario kind, coverage depth, tabs, entitlement, and description.
 */
public interface SubLedgerScenarioType<
        D extends SubLedgerData & InvocationData,
        P extends SubLedgerMasterWindow,
        R> extends ScenarioMeta {

    /** Builds this scenario's test data from live reference values and stamps its scenario type. */
    D loadData(R refs);

    /** Runs this scenario's UI interaction + assertions against {@code page}, using {@code data}. */
    boolean execute(D data, P page);

    /** Returns true if this scenario is an expected negative validation scenario. */
    default boolean isNegative() {
        return kind() == Kind.NEGATIVE || kind() == Kind.INLINE;
    }

    /** Returns true if this scenario attempts creating an entity with a pre-existing duplicate ID (VR-03). */
    default boolean isDuplicate() {
        return false;
    }

    /** Returns the expected validation error keywords for negative scenarios; null for positive/boundary. */
    default SubLedgerNegativeValidation getNegativeValidation() {
        return null;
    }

    @Override
    default Kind kind() {
        String n = ((Enum<?>) this).name();
        if (n.startsWith("NEG_") || n.startsWith("NEGATIVE_")) return Kind.NEGATIVE;
        if (n.startsWith("BOUND_") || n.startsWith("BOUNDARY_")) return Kind.BOUNDARY;
        if (n.startsWith("INLINE_")) return Kind.INLINE;
        if (n.startsWith("PERMISSION_")) return Kind.PERMISSION;
        return Kind.POSITIVE;
    }

    @Override
    default Coverage coverage() {
        return Coverage.UI_AND_BUSINESS_MANDATORY;
    }

    @Override
    default Set<String> tabs() {
        return Set.of();
    }

    @Override
    default String description() {
        return "Verify that " + ((Enum<?>) this).name() + " executes as expected.";
    }
}
