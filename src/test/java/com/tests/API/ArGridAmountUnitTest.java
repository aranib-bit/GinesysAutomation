package com.tests.API;

import com.gsl.api.integration.ArVoucherApiRequestMapper;
import com.gsl.api.model.apvoucher.ApVoucherAdjustmentDetail;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.testng.Assert.assertEquals;

public class ArGridAmountUnitTest {

    private static ApVoucherAdjustmentDetail adj(double amount) {
        return ApVoucherAdjustmentDetail.builder().adjustedAmount(amount).invoiceAdjustedAmountAfterDiscount(amount).build();
    }

    @Test
    public void reducesTheLastDocumentFirst() {
        List<ApVoucherAdjustmentDetail> l = List.of(adj(60.0), adj(34.5));
        ArVoucherApiRequestMapper.fitAdjustmentsTo(l, new BigDecimal("93.50"));
        assertEquals(l.get(0).getAdjustedAmount(), 60.0, 0.001);
        assertEquals(l.get(1).getAdjustedAmount(), 33.5, 0.001);
        assertEquals(l.get(1).getInvoiceAdjustedAmountAfterDiscount(), 33.5, 0.001);
    }

    @Test
    public void spillsIntoEarlierDocumentsWhenTheLastIsTooSmall() {
        List<ApVoucherAdjustmentDetail> l = List.of(adj(60.0), adj(0.5));
        ArVoucherApiRequestMapper.fitAdjustmentsTo(l, new BigDecimal("59.00"));
        assertEquals(l.get(0).getAdjustedAmount(), 59.0, 0.001);
        assertEquals(l.get(1).getAdjustedAmount(), 0.0, 0.001);
    }

    @Test
    public void leavesAdjustmentsAloneWhenTheyAreAlreadyWithinTheTarget() {
        List<ApVoucherAdjustmentDetail> l = List.of(adj(10.0));
        ArVoucherApiRequestMapper.fitAdjustmentsTo(l, new BigDecimal("12.00"));
        assertEquals(l.get(0).getAdjustedAmount(), 10.0, 0.001);
    }
}
