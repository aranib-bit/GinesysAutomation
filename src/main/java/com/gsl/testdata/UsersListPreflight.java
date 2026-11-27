package com.gsl.testdata;

import com.gsl.utils.Log;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Suite-start check of the users loaded from {@code UsersList.xlsx}, so a bad workbook stops the run with one readable
 * list instead of surfacing later as a mysterious login failure or pool timeout.
 *
 * <p>Pure logic over the already-loaded {@link UserCredential}s (no POI, no files), so it is unit-testable with
 * synthetic data. What it checks:
 * <ol>
 *   <li>No two rows share a username AND login type (a username may legitimately repeat across ERP and SSO).</li>
 *   <li>Every user resolved a password (from the per-user secret, the workbook cell, or the shared default secret).</li>
 *   <li>Legacy secret-looking columns ({@code APIKey}, {@code token}, ...) are present in a sheet; reported as a
 *       warning, never an error, because the existing workbook's {@code APIUsers} sheet is such a table.</li>
 * </ol>
 * The type/login-type validity and the "UI + WEBAPI is the only combination" rule are already enforced while rows are
 * parsed ({@link UserCredentialLoader#parseTypes}); a row that fails there is skipped and logged at load time.
 *
 * <p>Mode, from {@code -Dusers.preflight}: {@code fail} (default) throws on any error, {@code warn} logs the errors and
 * continues, {@code off} skips the check.
 */
public final class UsersListPreflight {

    public enum Severity { ERROR, WARNING }

    /** One finding. {@code message} never contains a password value. */
    public record Problem(Severity severity, String message) {}

    public static final String MODE_PROPERTY = "users.preflight";

    /** Column names (lower-cased, spaces removed — as the loader normalises headers) that look like stored secrets. */
    private static final Set<String> LEGACY_SECRET_COLUMNS = Set.of("apikey", "token", "secret", "clientsecret", "accesstoken", "refreshtoken");

    private UsersListPreflight() {}

    /** Checks the loaded credentials and returns every problem found (empty list = clean). */
    public static List<Problem> check(List<UserCredential> users) {
        List<Problem> problems = new ArrayList<>();
        Map<String, Integer> seen = new LinkedHashMap<>();
        for (UserCredential u : users) {
            String key = u.username().toLowerCase(Locale.ROOT) + "|" + u.loginType();
            seen.merge(key, 1, Integer::sum);
            if (u.password() == null || u.password().isEmpty()) {
                problems.add(new Problem(Severity.ERROR,
                        "User '" + u.username() + "' (" + u.loginType() + ") has no password: set user." + u.username()
                                + ".password or user.default.password in the environment's secrets, or fill the workbook cell."));
            }
        }
        seen.forEach((key, count) -> {
            if (count > 1) {
                String[] parts = key.split("\\|", 2);
                problems.add(new Problem(Severity.ERROR,
                        "Username '" + parts[0] + "' appears " + count + " times with login type " + parts[1]
                                + ": the pool would hand the same account to two tests."));
            }
        });
        return problems;
    }

    /**
     * Sheet-level check of the header names (already lower-cased with spaces removed). Returns a warning per legacy
     * secret column found.
     */
    public static List<Problem> checkHeaders(String sheetName, Set<String> normalisedHeaders) {
        List<Problem> problems = new ArrayList<>();
        for (String header : normalisedHeaders) {
            if (LEGACY_SECRET_COLUMNS.contains(header)) {
                problems.add(new Problem(Severity.WARNING,
                        "Sheet '" + sheetName + "' has a '" + header + "' column: a secret stored in a workbook that is committed "
                                + "or shared must be rotated and moved to the environment's secrets file."));
            }
        }
        return problems;
    }

    /** Reads {@code -Dusers.preflight}; unset means {@code fail}. @throws IllegalArgumentException for any other value */
    public static String mode() {
        String raw = System.getProperty(MODE_PROPERTY);
        if (raw == null || raw.isBlank()) {
            return "fail";
        }
        String m = raw.trim().toLowerCase(Locale.ROOT);
        if (!m.equals("fail") && !m.equals("warn") && !m.equals("off")) {
            throw new IllegalArgumentException("Invalid value '" + raw.trim() + "' for -D" + MODE_PROPERTY + ". Allowed: fail, warn, off");
        }
        return m;
    }

    /**
     * Runs the check on {@code users} under the configured {@link #mode()}: logs every finding, and in {@code fail} mode
     * throws {@link IllegalStateException} listing the errors so the suite stops before any test runs.
     */
    public static void run(List<UserCredential> users) {
        String mode = mode();
        if (mode.equals("off")) {
            Log.warn("[UsersListPreflight] -D{}=off - user list is not checked.", MODE_PROPERTY);
            return;
        }
        enforce(check(users), mode);
    }

    /** Logs {@code problems} and, for mode {@code fail}, throws when any is an {@link Severity#ERROR}. Public so the mode handling is unit-testable. */
    public static void enforce(List<Problem> problems, String mode) {
        List<Problem> errors = problems.stream().filter(p -> p.severity() == Severity.ERROR).toList();
        for (Problem p : problems) {
            if (p.severity() == Severity.WARNING) {
                Log.warn("[UsersListPreflight] {}", p.message());
            }
        }
        if (errors.isEmpty()) {
            Log.info("[UsersListPreflight] User list OK.");
            return;
        }
        StringBuilder sb = new StringBuilder(errors.size() + " problem(s) in the user list:");
        errors.forEach(e -> sb.append("\n  - ").append(e.message()));
        if (mode.equals("fail")) {
            throw new IllegalStateException("[UsersListPreflight] " + sb + "\nFix them, or run with -D" + MODE_PROPERTY + "=warn to continue anyway.");
        }
        Log.error("[UsersListPreflight] {} (continuing: -D{}={})", sb, MODE_PROPERTY, mode);
    }
}
