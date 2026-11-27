package com.gsl.utils.cheque;

import com.gsl.config.ConfigFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Public entry point for cheque number generation: resolves the configured {@link
 * ChequeNumberStrategy} (via {@link ChequeStrategyRotator#resolve(String)} and the
 * {@code cheque.country} finance config), then retries generation until a number not yet
 * handed out is produced. Backed by a process-wide {@link ConcurrentHashMap}-based set (all threads of this
 * classloader) and a short-lived claim file per number (other JVMs running at the same time) — not against
 * the database.
 */
public class UniqueChequeGenerator {

    private static final Set<String> generated = ConcurrentHashMap.newKeySet();

    /** @return a cheque number in the configured strategy's format, guaranteed not previously returned by this class since the last {@link #reset()}. */
    public static String generateUnique() {
        String key = ConfigFactory.getFinanceConfig().chequeCountry();
        ChequeNumberStrategy strategy = ChequeStrategyRotator.resolve(key);
        String cheque;
        do {
            cheque = strategy.generate();
        } while (!generated.add(cheque)
                || !com.gsl.database.reservation.FileClaimStore.tryAcquire("CHQGEN", cheque, "generated")); // atomic check-and-add in this JVM and across JVMs (the claim file expires with the claim TTL), retries on collision
        return cheque;
    }

    /** Clears the seen-cheque set, allowing previously generated numbers to be reissued. */
    public static void reset() {
        generated.clear();
    }
}
