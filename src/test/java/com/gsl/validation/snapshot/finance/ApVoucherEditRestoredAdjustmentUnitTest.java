package com.gsl.validation.snapshot.finance;

import com.gsl.validation.snapshot.TableSnapshot;
import com.gsl.validation.snapshot.VoucherSnapshot;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

/** Attribution of the restored sub-ledger adjustment to a single finvchdet line (no DB needed). */
public class ApVoucherEditRestoredAdjustmentUnitTest {

    private static VoucherSnapshot snapshot(List<Map<String, Object>> finvchdetRows) {
        return new VoucherSnapshot(Map.of("finvchdet", new TableSnapshot("finvchdet", finvchdetRows)));
    }

    @Test
    public void singleSubLedgerLineIsTheAdjustedLine() {
        VoucherSnapshot s = snapshot(List.of(
                Map.of("glcode", 14L, "slcode", 46L, "adjamt", 0),
                Map.of("glcode", 9L, "slcode", 0L, "adjamt", 0)));
        Assert.assertEquals(APVoucherEditChangeSets.adjustedLineKey(s), "glcode=14, slcode=46");
    }

    @Test(expectedExceptions = IllegalStateException.class)
    public void twoSubLedgerLinesCannotBeAttributed() {
        APVoucherEditChangeSets.adjustedLineKey(snapshot(List.of(
                Map.of("glcode", 14L, "slcode", 46L, "adjamt", 0),
                Map.of("glcode", 15L, "slcode", 47L, "adjamt", 0))));
    }

    @Test(expectedExceptions = IllegalStateException.class)
    public void noSubLedgerLineCannotBeAttributed() {
        APVoucherEditChangeSets.adjustedLineKey(snapshot(List.of(Map.of("glcode", 9L, "slcode", 0L, "adjamt", 0))));
    }
}
