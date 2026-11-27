package com.gsl.enums;

import java.util.Locale;

/**
 * How much of a package a run executes, selected with {@code -Dexec.speed=FAST|SLOW} (or the {@code EXEC_SPEED}
 * Jenkins parameter that passes it).
 *
 * <ul>
 *   <li>{@link #FAST} — the API tests plus a small, flagged subset of the UI rows.</li>
 *   <li>{@link #SLOW} — the full existing UI suite; API tests are not run.</li>
 * </ul>
 *
 * With the property absent there is no speed filter at all and the suite behaves exactly as it did before this option
 * existed — that is the "not set" state, represented by {@code null} from {@link #current()}, not a third constant.
 */
public enum ExecutionSpeed {
    FAST, SLOW;

    /** System property that carries the speed. */
    public static final String PROPERTY = "exec.speed";

    /**
     * Parses a speed value case-insensitively. Blank means "not set" and returns {@code null}.
     *
     * @throws IllegalArgumentException for any other value, naming the property and the accepted ones
     */
    public static ExecutionSpeed parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim().toUpperCase(Locale.ROOT);
        for (ExecutionSpeed s : values()) {
            if (s.name().equals(t)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Invalid value '" + raw.trim() + "' for -D" + PROPERTY + ". Allowed: FAST, SLOW");
    }

    /** The speed this JVM was asked to run at, or {@code null} when {@code -Dexec.speed} is not set. */
    public static ExecutionSpeed current() {
        return parse(System.getProperty(PROPERTY));
    }

    /** True only when the run was explicitly asked to be {@link #FAST}. */
    public static boolean isFastRun() {
        return current() == FAST;
    }
}
