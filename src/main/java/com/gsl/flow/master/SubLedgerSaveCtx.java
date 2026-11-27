package com.gsl.flow.master;

import com.gsl.validation.CombinedValidationError;
import org.testng.asserts.SoftAssert;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Execution context carrying state across Sub-Ledger save and validation steps.
 * Parallels {@code VoucherSaveCtx} for Finance vouchers.
 */
public class SubLedgerSaveCtx {

    /** Sub-Ledger ID (slid) saved or attempted. */
    public String slid;

    /** Sub-Ledger Name saved or attempted. */
    public String slname;

    /** Timestamp recorded immediately prior to clicking Save, used for creation_dt tolerance. */
    public LocalDateTime saveStartTime;

    /** Flag confirming that save verification passed without error dialogs or uncommitted state. */
    public boolean saveConfirmed = false;

    /** Soft assertions accumulator for save verification. */
    public final SoftAssert softAssert = new SoftAssert();

    /** Deferred validation failure areas collected across soft steps. */
    public final List<CombinedValidationError.Area> deferred = new ArrayList<>();
}
