package com.tests.API;

import com.gsl.api.integration.ApVoucherApiRequestMapper.AllocationLine;
import com.gsl.api.integration.ArVoucherApiRequestMapper;
import com.gsl.api.integration.GeneralVoucherApiRequestMapper;
import com.gsl.api.model.common.SubLedgerLookupResult;
import com.gsl.api.model.documentadjustment.PendingDocument;
import com.gsl.enums.AdjustmentType;
import com.gsl.testdata.Finance.Operations.Vouchers.ARVoucher.SubLedgerInformation;
import com.gsl.utils.dataprovider.source.finance.ApiVoucherSupport;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.List;

/** The pure parts of the GV and AR WebAPI request mappers (the lookups themselves need a live API). */
public class WebApiMappersUnitTest {

    private static final ApiVoucherSupport.Owner OWNER = new ApiVoucherSupport.Owner(1, "Hena Embroidery", 1, 1179635L, "2026-11-17T00:00:00");

    private static SubLedgerLookupResult sl(long code, String name, String slid) {
        return SubLedgerLookupResult.builder().slCode(code).slName(name).slid(slid).classType("C").glCode(14).build();
    }

    private static SubLedgerInformation row(String name, String id) {
        return new SubLedgerInformation("TC", "1", name, id, "GL", "Hena Embroidery", "", "No", new BigDecimal("100.00"), AdjustmentType.FIFO_SETOFF, null);
    }

    private static PendingDocument doc(String no, String date, String pending, String dc, String site) {
        PendingDocument d = new PendingDocument();
        setField(d, "entCode", "1" + no.hashCode() % 1000);
        setField(d, "document_No", no);
        setField(d, "document_Date", date);
        setField(d, "pending", new BigDecimal(pending));
        setField(d, "debit_Credit", dc);
        setField(d, "ref_Admsite_Name", site);
        return d;
    }

    private static void setField(Object o, String name, Object value) {
        try {
            var f = o.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(o, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    public void instrumentDateIsConvertedFromTheUiFormatAndFallsBackToTheWorkDate() {
        Assert.assertEquals(GeneralVoucherApiRequestMapper.instrumentDate("17/11/2026", "X"), "2026-11-17T00:00:00");
        Assert.assertEquals(GeneralVoucherApiRequestMapper.instrumentDate(null, "FALLBACK"), "FALLBACK");
        Assert.assertEquals(GeneralVoucherApiRequestMapper.instrumentDate("not a date", "FALLBACK"), "FALLBACK");
    }

    @Test
    public void arSubLedgerSharingANameIsToldApartBySlid() {
        List<SubLedgerLookupResult> offered = List.of(sl(206, "Acme", "X206"), sl(193, "Acme", "217"));
        Assert.assertEquals(ArVoucherApiRequestMapper.findSubLedger(offered, row("Acme", "217"), OWNER).getSlCode(), 193L);
        Assert.assertEquals(ArVoucherApiRequestMapper.findSubLedger(offered, row("Acme", "zzz"), OWNER).getSlCode(), 206L, "no slid match: first name match");
        Assert.assertThrows(org.testng.SkipException.class, () -> ArVoucherApiRequestMapper.findSubLedger(offered, row("Other", "nope"), OWNER));
    }

    @Test
    public void arAllocationTakesOldestDebitDocumentsFirstAndHonoursTheSiteFilter() {
        List<PendingDocument> pending = List.of(
                doc("INV-2", "2026-02-01T00:00:00", "60", "D", "Hena Embroidery"),
                doc("INV-1", "2026-01-01T00:00:00", "50", "D", "Hena Embroidery"),
                doc("CN-9", "2025-12-01T00:00:00", "500", "C", "Hena Embroidery"),     // credit side: not an AR invoice
                doc("INV-3", "2026-03-01T00:00:00", "40", "D", "Other Site"));
        List<AllocationLine> lines = ArVoucherApiRequestMapper.allocate(pending, new BigDecimal("80"), null);
        Assert.assertEquals(lines.size(), 2);
        Assert.assertEquals(lines.get(0).document().getDocument_No(), "INV-1");
        Assert.assertEquals(lines.get(0).amount(), new BigDecimal("50"));
        Assert.assertEquals(lines.get(1).amount(), new BigDecimal("30"), "the last document is drawn partially");
        Assert.assertNull(ArVoucherApiRequestMapper.allocate(pending, new BigDecimal("1000"), null), "not covered -> null");
        Assert.assertEquals(ArVoucherApiRequestMapper.eligibleTotal(pending, "Hena Embroidery"), new BigDecimal("110"));
        Assert.assertEquals(ArVoucherApiRequestMapper.eligibleTotal(pending, "Other Site"), new BigDecimal("40"));
    }
}
