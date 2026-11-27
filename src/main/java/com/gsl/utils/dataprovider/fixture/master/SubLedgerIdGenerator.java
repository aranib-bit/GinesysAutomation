package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.enums.SubLedgerDomain;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generator for idempotent Sub-Ledger IDs across test runs.
 * Produces unique IDs within the 25-character {@code finsl.slid} column limit.
 *
 * <p>
 * Format: {@code {PREFIX}_{YYMMDDHHmmss}_{RAND4}} (20 characters total).
 */
public final class SubLedgerIdGenerator {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private SubLedgerIdGenerator() {
    }

    /**
     * Generates a unique Sub-Ledger ID for the specified domain.
     *
     * @param domain the sub-ledger domain entity
     * @return unique ID (e.g. "VN_2611192358_1234")
     */
    public static String generateId(SubLedgerDomain domain) {
        String prefix = getPrefix(domain);
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return prefix + "_" + timestamp + "_" + rand;
    }

    /**
     * Generates a unique Vendor ID (prefix "VN").
     */
    public static String generateVendorId() {
        return generateId(SubLedgerDomain.VENDOR);
    }

    /**
     * Generates a unique, max-length (25 characters) ID for boundary testing (VR-19).
     * Guaranteed to be unique per invocation and fit within the 25-character {@code finsl.slid} column limit.
     */
    public static String generateMaxLenId(SubLedgerDomain domain) {
        String base = generateId(domain);
        int diff = 25 - base.length();
        if (diff > 0) {
            return base + "9".repeat(diff);
        }
        return base.substring(0, 25);
    }

    /**
     * Generates a safe, unique Alias within the 25-character {@code finsl.abbre}
     * column limit.
     */
    public static String generateAlias(String slid) {
        if (slid == null || slid.isBlank())
            return "AL";
        String candidate = "AL_" + slid.trim();
        if (candidate.length() > 25) {
            return candidate.substring(0, 25);
        }
        return candidate;
    }

    /**
     * Resolves an ID string: if null, blank, or "DYNAMIC", generates a unique ID
     * for the domain.
     * Otherwise returns the provided ID unmodified.
     */
    public static String resolveId(String id, SubLedgerDomain domain) {
        if (id == null || id.isBlank() || "DYNAMIC".equalsIgnoreCase(id.trim())) {
            return generateId(domain);
        }
        return id;
    }

    public static String getPrefix(SubLedgerDomain domain) {
        if (domain == null)
            return "SL";
        return switch (domain) {
            case VENDOR -> "VN";
            case CUSTOMER -> "CU";
            case SUB_LEDGER_OTHER -> "SO";
            case SUB_LEDGER_EMPLOYEE -> "SE";
            case CHANNEL -> "CH";
        };
    }
}
