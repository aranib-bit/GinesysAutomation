package com.tests.API;

import com.gsl.database.DocumentReservationRegistry;
import com.gsl.database.ReferenceSiteAmountRegistry;

import java.math.BigDecimal;

/** Child JVM used by {@link DataClaimsUnitTest}: tries one claim and prints ACQUIRED or REFUSED (leaving the claim unreleased on purpose). */
public final class ClaimProbeMain {

    private ClaimProbeMain() {}

    public static void main(String[] args) {
        String mode = args[0];
        boolean ok;
        if ("doc".equals(mode)) {
            ok = DocumentReservationRegistry.tryReserve(args[1]);
        } else {
            ok = ReferenceSiteAmountRegistry.tryReserve("SL", "1", args[1], new BigDecimal(args[2]), new BigDecimal(args[3]));
        }
        System.out.println(ok ? "PROBE:ACQUIRED" : "PROBE:REFUSED");
        System.exit(0);
    }
}
