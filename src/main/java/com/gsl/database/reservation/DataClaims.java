package com.gsl.database.reservation;

import com.gsl.utils.Log;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * One place to take, check and give back claims on data that two concurrently running tests (or two runs) must not both use: the typed front of the
 * claim layers. In-JVM claims are the existing registries ({@code DocumentReservationRegistry}, {@code ReferenceSiteAmountRegistry}, which now also call
 * {@link FileClaimStore} so every existing caller is protected across JVMs too); this class adds the namespaces the API tests need beyond documents:
 * existing vouchers, master-data creation, doc-scheme capacity.
 *
 * <p>Two uses:
 * <ul>
 *   <li>{@link #tryReserve}/{@link #release}/{@link #releaseCurrentThread}: non-blocking exclusive claim of one key (a voucher code, a scheme slot);
 *       the thread's claims are tracked so a test's {@code finally} gives them all back.</li>
 *   <li>{@link #withClaim}: <em>serialise</em> a check-then-create (an extinct vendor, a TDS section, a ledger or cheque book): the caller waits for
 *       the claim, runs the supplier (which re-checks inside the claim, then creates), and releases - so N threads create one record, not N.</li>
 * </ul>
 */
public final class DataClaims {

    /** What is claimed. The namespace is also the sub-folder of the cross-process store. */
    public enum Namespace { DOC, CHQ, REFSITE, VCH, MD, SCHEME }

    private static final Set<String> HELD = ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<Set<String>> MINE = ThreadLocal.withInitial(LinkedHashSet::new);
    private static final ConcurrentHashMap<String, ReentrantLock> JVM_LOCKS = new ConcurrentHashMap<>();

    private DataClaims() {}

    private static String id(Namespace ns, String key) {
        return ns.name() + "/" + key;
    }

    /** Takes {@code ns/key} for the current thread; false when another thread of this JVM or another live JVM holds it. */
    public static boolean tryReserve(Namespace ns, String key) {
        String id = id(ns, key);
        if (!HELD.add(id)) {
            Log.debug("[DataClaims] {} held by another thread - refused to {}", id, Thread.currentThread().getName());
            return false;
        }
        if (!FileClaimStore.tryAcquire(ns.name(), key, Thread.currentThread().getName())) {
            HELD.remove(id);
            Log.debug("[DataClaims] {} held by another JVM - refused to {}", id, Thread.currentThread().getName());
            return false;
        }
        MINE.get().add(id);
        Log.debug("[DataClaims] {} reserved by {}", id, Thread.currentThread().getName());
        return true;
    }

    /** True when the key is held by anyone (this JVM's threads or another live JVM). */
    public static boolean isHeld(Namespace ns, String key) {
        return HELD.contains(id(ns, key)) || FileClaimStore.heldByOtherJvm(ns.name(), key);
    }

    /** Gives {@code ns/key} back, whichever thread of this JVM took it. */
    public static void release(Namespace ns, String key) {
        String id = id(ns, key);
        HELD.remove(id);
        MINE.get().remove(id);
        FileClaimStore.release(ns.name(), key);
    }

    /** Gives back everything the current thread took through {@link #tryReserve} - call from a test's {@code finally}/teardown. */
    public static void releaseCurrentThread() {
        List<String> ids = new ArrayList<>(MINE.get());
        for (String id : ids) {
            int slash = id.indexOf('/');
            HELD.remove(id);
            FileClaimStore.release(id.substring(0, slash), id.substring(slash + 1));
        }
        if (!ids.isEmpty()) Log.debug("[DataClaims] thread {} released {}", Thread.currentThread().getName(), ids);
        MINE.remove();
    }

    /** What the current thread holds right now (for the report's "Reserved data" table). */
    public static List<String> heldByCurrentThread() {
        return new ArrayList<>(MINE.get());
    }

    /** Every claim any thread of this JVM holds right now. */
    public static List<String> heldByThisJvm() {
        return new ArrayList<>(HELD);
    }

    /** A held master-data claim; {@link #close()} gives it back (use in try-with-resources). */
    public static final class Hold implements AutoCloseable {
        private final Namespace ns;
        private final String key;
        private final ReentrantLock jvm;
        private final boolean filed;

        private Hold(Namespace ns, String key, ReentrantLock jvm, boolean filed) {
            this.ns = ns;
            this.key = key;
            this.jvm = jvm;
            this.filed = filed;
        }

        @Override
        public void close() {
            if (filed) FileClaimStore.release(ns.name(), key);
            jvm.unlock();
        }
    }

    /**
     * Waits (up to {@code timeoutSeconds}) for the master-data claim {@code ns/key} and holds it until {@link Hold#close()}: the caller must re-check
     * whether the record now exists (another thread or JVM may have just created it) and create it only if not.
     *
     * @throws IllegalStateException when the claim could not be had in time
     */
    public static Hold hold(Namespace ns, String key, int timeoutSeconds) {
        String id = id(ns, key);
        ReentrantLock jvm = JVM_LOCKS.computeIfAbsent(id, k -> new ReentrantLock(true));
        try {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds);
            if (!jvm.tryLock(timeoutSeconds, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out after " + timeoutSeconds + "s waiting for the claim " + id + " held by another thread");
            }
            boolean filed = false;
            try {
                if (jvm.getHoldCount() == 1) {
                    while (!(filed = FileClaimStore.tryAcquire(ns.name(), key, Thread.currentThread().getName()))) {
                        if (System.nanoTime() > deadline) {
                            throw new IllegalStateException("Timed out after " + timeoutSeconds + "s waiting for the claim " + id + " held by another JVM");
                        }
                        Thread.sleep(250);
                    }
                }
            } catch (InterruptedException | RuntimeException e) {
                jvm.unlock();
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for the claim " + id, e);
                }
                throw (RuntimeException) e;
            }
            Log.debug("[DataClaims] {} claimed for a check-then-create by {}", id, Thread.currentThread().getName());
            return new Hold(ns, key, jvm, filed);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the claim " + id, e);
        }
    }

    /** Runs {@code action} while holding the master-data claim {@code ns/key}; see {@link #hold}. */
    public static <T> T withClaim(Namespace ns, String key, int timeoutSeconds, Supplier<T> action) {
        try (Hold ignored = hold(ns, key, timeoutSeconds)) {
            return action.get();
        }
    }

    /** {@link #withClaim(Namespace, String, int, Supplier)} for an action with no result. */
    public static void withClaim(Namespace ns, String key, int timeoutSeconds, Runnable action) {
        withClaim(ns, key, timeoutSeconds, () -> {
            action.run();
            return null;
        });
    }

    /** Suite start: clears stale claim files of this environment. */
    public static void onSuiteStart() {
        FileClaimStore.sweepStale();
    }

    /** Test cleanup: forgets every in-JVM claim and deletes this JVM's claim files. */
    public static void clearAll() {
        HELD.clear();
        MINE.remove();
        FileClaimStore.releaseAllOwnedByThisJvm();
    }
}
