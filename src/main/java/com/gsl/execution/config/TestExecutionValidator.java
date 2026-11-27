package com.gsl.execution.config;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Validates raw {@code fw.*} values against the enum allowlists; invalid input fails before any test runs. */
public final class TestExecutionValidator {

    private TestExecutionValidator() {}

    /**
     * Parses a comma-separated list of enum names (case-insensitive). Blank or {@code ALL} means no
     * restriction and yields an empty set.
     *
     * @param ignored constants that exist on the enum but are not selectable (e.g. {@code AppOperation.NONE})
     * @throws IllegalArgumentException naming the property, the bad token and the allowed values
     */
    public static <E extends Enum<E>> Set<E> parseEnumList(Class<E> type, String property, String raw, Set<E> ignored) {
        EnumSet<E> result = EnumSet.noneOf(type);
        if (raw == null || raw.isBlank()) {
            return result;
        }
        Set<E> allowed = EnumSet.allOf(type);
        allowed.removeAll(ignored);
        for (String token : raw.split(",")) {
            String t = token.trim().toUpperCase(Locale.ROOT);
            if (t.isEmpty()) {
                continue;
            }
            if (t.equals("ALL")) {
                return EnumSet.noneOf(type);
            }
            E match = allowed.stream().filter(e -> e.name().equals(t)).findFirst().orElseThrow(() ->
                    new IllegalArgumentException("Invalid value '" + token.trim() + "' for -D" + property
                            + ". Allowed: ALL, " + allowed.stream().map(Enum::name).collect(Collectors.joining(", "))));
            result.add(match);
        }
        return result;
    }

    /** Parses a plain string filter; blank or {@code ALL} means no restriction (null). */
    public static String parseText(String raw) {
        if (raw == null || raw.isBlank() || raw.trim().equalsIgnoreCase("ALL")) {
            return null;
        }
        return raw.trim();
    }

    /** Parses a boolean switch; null/blank is false, anything but true/false is rejected. */
    public static boolean parseFlag(String property, String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        String t = raw.trim().toLowerCase(Locale.ROOT);
        if (!Arrays.asList("true", "false").contains(t)) {
            throw new IllegalArgumentException("Invalid value '" + raw + "' for -D" + property + ". Allowed: true, false");
        }
        return t.equals("true");
    }
}
