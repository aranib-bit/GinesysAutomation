package com.gsl.api.validator;

import com.gsl.validation.api.ApiCheckRow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Explicit, collecting assertions for an API call: every check becomes an {@link ApiCheckRow} (Check, Expected, Actual, Status) so the
 * existing "API Validation" table in the Extent report shows what was asserted and what came back, and a failure reads
 * "expected 409, got 200" rather than a generic exception. Nothing throws while checking; the caller decides (soft assert) once
 * every check has run.
 *
 * <p>Opt-in and additive: it is used by the new API tests only. {@code ApiClient#validateResponse} and every existing caller keep
 * their current behaviour.
 */
public final class ApiAssert {

    private final String group;
    private final List<ApiCheckRow> rows = new ArrayList<>();

    private ApiAssert(String group) {
        this.group = group;
    }

    /** A new set of checks shown under {@code group} (the group is the row heading in the report table). */
    public static ApiAssert on(String group) {
        return new ApiAssert(group);
    }

    /** The HTTP status is exactly {@code expected}. */
    public ApiAssert status(ApiResult result, int expected) {
        boolean ok = result.status() == expected;
        return add("HTTP status", String.valueOf(expected), result.status() + bodyHint(result, ok), ok);
    }

    /** On a failed status check, the start of the response body: a refusal's reason is in the body, and without it "got 400" cannot be acted on. */
    private static String bodyHint(ApiResult result, boolean ok) {
        if (ok || result.body() == null || result.body().isBlank()) {
            return "";
        }
        String flat = result.body().replaceAll("\\s+", " ").trim();
        return " [body: " + (flat.length() > 400 ? flat.substring(0, 400) + "..." : flat) + "]";
    }

    /** The HTTP status is one of {@code allowed} (for an endpoint that answers 200 or 201). */
    public ApiAssert statusIn(ApiResult result, int... allowed) {
        String expected = Arrays.stream(allowed).mapToObj(String::valueOf).collect(Collectors.joining(" or "));
        boolean ok = Arrays.stream(allowed).anyMatch(a -> a == result.status());
        return add("HTTP status", expected, result.status() + bodyHint(result, ok), ok);
    }

    /** The value at {@code path} in the JSON body equals {@code expected} (compared as text, so {@code true} matches a JSON boolean). */
    public ApiAssert jsonEquals(ApiResult result, String path, Object expected) {
        String actual = result.jsonString(path);
        return add(path, String.valueOf(expected), String.valueOf(actual), Objects.equals(String.valueOf(expected), actual));
    }

    /** The value at {@code path} in the JSON body is present and not blank. */
    public ApiAssert jsonNotBlank(ApiResult result, String path) {
        String actual = result.jsonString(path);
        boolean ok = actual != null && !actual.isBlank();
        return add(path, "present", ok ? actual : String.valueOf(actual), ok);
    }

    /** Free-form equality check for values read from somewhere else (read-back, DB). */
    public ApiAssert equal(String check, Object expected, Object actual) {
        return add(check, String.valueOf(expected), String.valueOf(actual), Objects.equals(String.valueOf(expected), String.valueOf(actual)));
    }

    /** A boolean condition with a description of what was expected and what was seen. */
    public ApiAssert that(String check, String expected, String actual, boolean ok) {
        return add(check, expected, actual, ok);
    }

    private ApiAssert add(String check, String expected, String actual, boolean ok) {
        rows.add(new ApiCheckRow(group, check, expected, actual, ok));
        return this;
    }

    /** Every check so far, in the order made. */
    public List<ApiCheckRow> rows() {
        return List.copyOf(rows);
    }

    public boolean allPassed() {
        return rows.stream().allMatch(ApiCheckRow::passed);
    }

    /** One readable line per failed check, for an assertion message. */
    public List<String> failures() {
        return rows.stream().filter(r -> !r.passed())
                .map(r -> group + " / " + r.check() + ": expected " + r.expected() + ", got " + r.actual())
                .toList();
    }
}
