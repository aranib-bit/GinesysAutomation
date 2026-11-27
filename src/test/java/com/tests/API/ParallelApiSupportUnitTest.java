package com.tests.API;

import com.gsl.api.integration.VoucherDocSchemeSupport;
import com.gsl.database.DocumentReservationRegistry;
import com.gsl.database.reservation.DataClaims;
import com.gsl.listeners.ApiParallelismListener;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** The pure rules behind running the API twins in parallel: thread clamp, doc-scheme capacity slots, own-hold-aware FIFO claim. */
public class ParallelApiSupportUnitTest {

    @BeforeClass
    public void claimsFolder() throws Exception {
        System.setProperty("claims.dir", Files.createTempDirectory("claims-par").toString());
    }

    @AfterMethod
    public void clean() {
        DataClaims.clearAll();
        DocumentReservationRegistry.clearAll();
    }

    @Test
    public void threadsAreClampedToHalfTheWebApiUsersAndNeverBelowOne() {
        Assert.assertEquals(ApiParallelismListener.clamp(4, 11), 4);
        Assert.assertEquals(ApiParallelismListener.clamp(8, 11), 5, "11 users: at most 5 tests, each may briefly hold a second login");
        Assert.assertEquals(ApiParallelismListener.clamp(4, 2), 1);
        Assert.assertEquals(ApiParallelismListener.clamp(0, 11), 1);
        Assert.assertEquals(ApiParallelismListener.clamp(4, 0), 4, "no WEBAPI users configured: legacy UI-user fallback, no clamp");
    }

    @Test
    public void aNearlyFullDocSchemeIsNotHandedToMoreTestsThanItHasNumbersLeft() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(5);
        AtomicInteger granted = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();
        List<java.util.concurrent.Future<?>> fs = new java.util.ArrayList<>();
        for (int i = 0; i < 5; i++) {
            fs.add(pool.submit(() -> {
                try {
                    VoucherDocSchemeSupport.claimCapacity("APVoucher", 214, 3);   // 3 numbers left
                    granted.incrementAndGet();
                    Thread.sleep(300);                                            // hold it while the others try
                } catch (IllegalStateException e) {
                    refused.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        for (java.util.concurrent.Future<?> f : fs) f.get();
        pool.shutdown();
        Assert.assertEquals(granted.get(), 3, "exactly the numbers left");
        Assert.assertEquals(refused.get(), 2);
    }

    @Test
    public void aThreadKeepsItsOwnDocSchemeSlotWhenTheSchemeIsResolvedTwice() {
        VoucherDocSchemeSupport.claimCapacity("APVoucher", 215, 1);
        VoucherDocSchemeSupport.claimCapacity("APVoucher", 215, 1);   // data source and mapper both resolve it: no second slot, no refusal
        Assert.assertEquals(DataClaims.heldByCurrentThread().size(), 1);
    }

    @Test
    public void aFifoClaimCountsDocumentsTheThreadAlreadyHoldsAndRollsBackOnlyWhatItTook() throws Exception {
        Assert.assertTrue(DocumentReservationRegistry.tryReserve("D-A"));   // the data source reserved this one for the scenario
        Assert.assertTrue(DocumentReservationRegistry.reserveAllAllowingOwn("sl", List.of("D-A", "D-B", "D-C")), "own D-A counts as held, B and C are taken");
        Assert.assertTrue(DocumentReservationRegistry.heldByCurrentThread().containsAll(List.of("D-A", "D-B", "D-C")));

        Thread other = new Thread(() -> DocumentReservationRegistry.tryReserve("D-X"));
        other.start();
        other.join();
        Assert.assertFalse(DocumentReservationRegistry.reserveAllAllowingOwn("sl2", List.of("D-Y", "D-X")), "D-X is held by another thread");
        Assert.assertFalse(DocumentReservationRegistry.heldByCurrentThread().contains("D-Y"), "what this call newly took is given back");
        Assert.assertTrue(DocumentReservationRegistry.heldByCurrentThread().contains("D-A"), "earlier holds stay");
    }
}
