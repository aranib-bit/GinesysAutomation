package com.tests.API;

import com.gsl.diagnostics.RootCause;
import com.gsl.diagnostics.RootCauseCategory;
import com.gsl.diagnostics.RootCauseClassifier;
import com.gsl.diagnostics.RootCauseInputs;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter.ListOperationFailedException;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter.OperationResult;
import com.gsl.reports.FailureCategory;
import com.gsl.reports.FailureClassifier;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/** A failed list column operation must reach both failure analyzers with its typed reason, not a pattern-matched message. */
public class ListOperationClassifierUnitTest {

    private static ListOperationFailedException failure(OperationResult.Reason reason, String message) {
        return new ListOperationFailedException(OperationResult.failed(reason, message, "Payment Status",
                "choice [Success]", List.of("column [Payment Status] shown", "opened Filters flyout (kind CHOICE)")));
    }

    @Test
    public void workbookClassifierMapsReasonToCategoryAndOneDetailRow() {
        FailureClassifier.Outcome o = FailureClassifier.classify(
                failure(OperationResult.Reason.OPTION_NOT_OFFERED, "option(s) [Success] are not offered; available: []"),
                "FAIL", List.of());
        Assert.assertEquals(o.category(), FailureCategory.ELEMENT_NOT_FOUND);
        Assert.assertEquals(o.details().size(), 1);
        Assert.assertEquals(o.details().get(0).getComponent(), "Column [Payment Status]");
        Assert.assertTrue(o.details().get(0).getActual().startsWith("OPTION_NOT_OFFERED"));
        Assert.assertTrue(o.summary().contains("Payment Status"));
    }

    @Test
    public void workbookClassifierMapsBlockedClickAndTypeMismatch() {
        Assert.assertEquals(FailureClassifier.classify(failure(OperationResult.Reason.CLICK_BLOCKED, "x"), "FAIL", List.of()).category(),
                FailureCategory.CLICK_BLOCKED);
        Assert.assertEquals(FailureClassifier.classify(failure(OperationResult.Reason.TYPE_MISMATCH, "x"), "FAIL", List.of()).category(),
                FailureCategory.UI_VALIDATION);
    }

    @Test
    public void rootCauseUsesTheTypedReasonEvenWhenWrapped() {
        Throwable wrapped = new RuntimeException("Step failed", failure(OperationResult.Reason.MASK_BLOCKING, "mask still visible"));
        RootCause rc = RootCauseClassifier.classify(inputs(wrapped));
        Assert.assertEquals(rc.category(), RootCauseCategory.EXTJS_MASK_BLOCKING);

        RootCause generic = RootCauseClassifier.classify(inputs(failure(OperationResult.Reason.FILTER_NOT_APPLIED, "grid unchanged")));
        Assert.assertEquals(generic.category(), RootCauseCategory.LIST_OPERATION_FAILED);
        Assert.assertTrue(generic.detail().contains("steps:"));
    }

    /** Builds the inputs with only the throwable set (private constructor, via reflection) — no browser, network or logging pipeline needed. */
    private static RootCauseInputs inputs(Throwable t) {
        try {
            var ctor = RootCauseInputs.class.getDeclaredConstructors()[0];
            ctor.setAccessible(true);
            return (RootCauseInputs) ctor.newInstance(t, List.of(), List.of(), null, null, false, "");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
