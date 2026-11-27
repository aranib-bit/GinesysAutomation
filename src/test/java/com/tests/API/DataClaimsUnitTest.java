package com.tests.API;

import com.gsl.database.DocumentReservationRegistry;
import com.gsl.database.ReferenceSiteAmountRegistry;
import com.gsl.database.reservation.DataClaims;
import com.gsl.database.reservation.DataClaims.Namespace;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/** The claim layers: in-JVM exclusivity, serialised check-then-create, and the cross-JVM guarantee (a real second JVM is spawned). */
public class DataClaimsUnitTest {

    private static Path dir;

    @BeforeClass
    public void claimsFolder() throws Exception {
        dir = Files.createTempDirectory("claims-test");
        System.setProperty("claims.dir", dir.toString());
    }

    @AfterMethod
    public void clean() {
        DataClaims.clearAll();
        DocumentReservationRegistry.clearAll();
        ReferenceSiteAmountRegistry.clearAll();
    }

    /** Runs the probe in a separate JVM against the same claims folder and returns what it printed. */
    private static String probe(String... args) throws Exception {
        List<String> cmd = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dclaims.dir=" + dir, "-cp", System.getProperty("java.class.path"), "com.tests.API.ClaimProbeMain"));
        cmd.addAll(List.of(args));
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        String found = "NO-OUTPUT";
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("PROBE:")) found = line.substring(6);
            }
        }
        p.waitFor();
        return found;
    }

    @Test
    public void aClaimIsExclusiveUntilReleased() {
        Assert.assertTrue(DataClaims.tryReserve(Namespace.VCH, "1187001"));
        Assert.assertFalse(DataClaims.tryReserve(Namespace.VCH, "1187001"), "same key twice is refused");
        Assert.assertTrue(DataClaims.tryReserve(Namespace.VCH, "1187002"), "another key is independent");
        Assert.assertTrue(DataClaims.isHeld(Namespace.VCH, "1187001"));
        DataClaims.release(Namespace.VCH, "1187001");
        Assert.assertFalse(DataClaims.isHeld(Namespace.VCH, "1187001"));
        Assert.assertTrue(DataClaims.tryReserve(Namespace.VCH, "1187001"));
    }

    @Test
    public void releaseCurrentThreadGivesBackEverythingTheThreadTook() {
        DataClaims.tryReserve(Namespace.DOC, "A");
        DataClaims.tryReserve(Namespace.SCHEME, "214");
        Assert.assertEquals(DataClaims.heldByCurrentThread().size(), 2);
        DataClaims.releaseCurrentThread();
        Assert.assertTrue(DataClaims.heldByCurrentThread().isEmpty());
        Assert.assertTrue(DataClaims.tryReserve(Namespace.DOC, "A"));
    }

    @Test
    public void exactlyOneOfManyRacingThreadsWins() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger wins = new AtomicInteger();
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < 8; i++) fs.add(pool.submit(() -> { if (DocumentReservationRegistry.tryReserve("RACE-DOC")) wins.incrementAndGet(); }));
        for (Future<?> f : fs) f.get();
        pool.shutdown();
        Assert.assertEquals(wins.get(), 1);
    }

    @Test
    public void aCheckThenCreateRunsOnceWhenManyThreadsWantTheSameRecord() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(6);
        AtomicInteger created = new AtomicInteger();
        boolean[] exists = {false};
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            fs.add(pool.submit(() -> DataClaims.withClaim(Namespace.MD, "ledger:test", 30, () -> {
                if (!exists[0]) {                       // re-check inside the claim
                    try { Thread.sleep(150); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    exists[0] = true;
                    created.incrementAndGet();
                }
            })));
        }
        for (Future<?> f : fs) f.get();
        pool.shutdown();
        Assert.assertEquals(created.get(), 1, "the record is created once, not once per thread");
    }

    @Test
    public void aSecondJvmIsRefusedWhileTheFirstHoldsTheDocumentAndGetsItAfterRelease() throws Exception {
        Assert.assertTrue(DocumentReservationRegistry.tryReserve("VP/CROSS/1"));
        Assert.assertEquals(probe("doc", "VP/CROSS/1"), "REFUSED", "the other JVM must not take a document this JVM holds");
        DocumentReservationRegistry.release("VP/CROSS/1");
        Assert.assertEquals(probe("doc", "VP/CROSS/1"), "ACQUIRED");
    }

    @Test
    public void aClaimLeftByAJvmThatHasExitedIsTakenOver() throws Exception {
        Assert.assertEquals(probe("doc", "VP/CROSS/2"), "ACQUIRED");     // the child exits without releasing
        Assert.assertTrue(DocumentReservationRegistry.tryReserve("VP/CROSS/2"), "its owner is gone, so the claim is stale");
    }

    @Test
    public void aReferenceSiteCeilingIsSharedAcrossJvms() throws Exception {
        Assert.assertTrue(ReferenceSiteAmountRegistry.tryReserve("SL", "1", "SITE-X", new BigDecimal("60"), new BigDecimal("100")));
        Assert.assertEquals(probe("amt", "SITE-X", "50", "100"), "REFUSED", "60 + 50 exceeds the pending 100");
        Assert.assertEquals(probe("amt", "SITE-X", "40", "100"), "ACQUIRED", "60 + 40 fits");
        ReferenceSiteAmountRegistry.releaseCurrentThread();
        Assert.assertTrue(ReferenceSiteAmountRegistry.tryReserve("SL", "1", "SITE-X", new BigDecimal("60"), new BigDecimal("100")),
                "the child JVM is gone, so only this JVM's own holding counts again");
    }
}
