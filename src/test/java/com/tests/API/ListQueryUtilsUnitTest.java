package com.tests.API;

import com.gsl.pages.enums.Finance.Operations.Common.ApprovalStatus;
import com.gsl.pages.enums.Finance.Operations.Common.PaymentStatus;
import com.gsl.utils.list.ColumnOperation;
import com.gsl.utils.list.CalendarMath;
import com.gsl.utils.list.ListAssertions;
import com.gsl.utils.list.ListOperator;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.YearMonth;

/** Pure unit tests for the list utilities (no browser, no DB). */
public class ListQueryUtilsUnitTest {

    @Test
    public void calendarMathMovesAcrossYearBoundaries() {
        Assert.assertEquals(CalendarMath.parseHeader("November 2026"), YearMonth.of(2026, 11));
        Assert.assertEquals(CalendarMath.monthsToMove(YearMonth.of(2026, 11), YearMonth.of(2026, 11)), 0);
        Assert.assertEquals(CalendarMath.monthsToMove(YearMonth.of(2026, 11), YearMonth.of(2027, 2)), 3);
        Assert.assertEquals(CalendarMath.monthsToMove(YearMonth.of(2026, 11), YearMonth.of(2025, 12)), -11);
    }

    @Test
    public void calendarCellLabelHasNoYearAndPadsDay() {
        Assert.assertEquals(CalendarMath.cellLabel(LocalDate.of(2026, 11, 5)), "November 05");
        Assert.assertEquals(CalendarMath.cellLabel(LocalDate.of(2027, 2, 28)), "February 28");
    }

    @Test
    public void choiceOperationCarriesLabelsAndDbValues() {
        ColumnOperation op = ColumnOperation.choice(PaymentStatus.SUCCESS, PaymentStatus.NOT_APPLICABLE);
        ColumnOperation.Choice choice = (ColumnOperation.Choice) op;
        Assert.assertEquals(choice.labels(), java.util.List.of("Success", "Not Applicable"));
        Assert.assertEquals(choice.dbValues(), java.util.List.of("Success", "Not Applicable"));
        Assert.assertEquals(ApprovalStatus.PENDING_FOR_APPROVAL.screenLabel(), "Pending for Approval");
        Assert.assertTrue(op.describe().contains("Success"));
    }

    @Test
    public void operatorTemplatesBuildBoundPredicates() {
        Assert.assertEquals(ListOperator.CONTAINS.predicate("vouchernumber", "p0"), "v.vouchernumber::text ILIKE :p0");
        Assert.assertEquals(ListOperator.CONTAINS.bindValue("50%_x"), "%50\\%\\_x%");
        Assert.assertEquals(ListOperator.EQUALS.bindValue("AbC"), "AbC");
    }

    @Test
    public void knownFindingsMatchOnMessageAndOptionalColumns() {
        java.util.Properties p = new java.util.Properties();
        p.setProperty("SORT.match", "Saved grid state differs");
        p.setProperty("DATE.match", "APP_ERROR_DIALOG");
        p.setProperty("DATE.columns", "Instrument Date,BRS Date");
        p.setProperty("DATE.note", "text columns");
        com.gsl.utils.list.KnownFindings k = com.gsl.utils.list.KnownFindings.of(p);
        Assert.assertEquals(k.classify("Saved grid state differs from the grid after 10 s").get().id(), "SORT");
        Assert.assertEquals(k.classify("List operation FAILED (APP_ERROR_DIALOG) — column [BRS Date], date ON 2026-10-07").get().id(), "DATE");
        Assert.assertTrue(k.classify("List operation FAILED (APP_ERROR_DIALOG) — column [Voucher Date], date ON x").isEmpty());
        Assert.assertTrue(k.classify("something else").isEmpty());
        Assert.assertTrue(k.classify(null).isEmpty());
    }

    @Test
    public void valuesEqualComparesDatesNumbersAndText() {
        Assert.assertTrue(ListAssertions.valuesEqual(ListAssertions.Kind.NUMBER, new java.math.BigDecimal("4888.00"), "4,888.00"));
        Assert.assertTrue(ListAssertions.valuesEqual(ListAssertions.Kind.DATE, java.sql.Timestamp.valueOf("2026-11-05 00:00:00"), "05/11/2026"));
        Assert.assertTrue(ListAssertions.valuesEqual(ListAssertions.Kind.TEXT, " Hena Embroidery ", "hena embroidery"));
        Assert.assertFalse(ListAssertions.valuesEqual(ListAssertions.Kind.TEXT, "A", "B"));
    }
}
