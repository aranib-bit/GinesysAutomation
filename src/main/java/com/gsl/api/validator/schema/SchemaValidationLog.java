package com.gsl.api.validator.schema;

import com.gsl.validation.ApiValidationLevel;
import com.gsl.validation.ValidationSwitches;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects, for the API test running on this thread, the schema validation of every API call it makes. A test opts in with {@link #begin()}
 * (nothing is validated or kept otherwise, so backfill and other flows are unaffected) and ends with {@link #end()}.
 *
 * <p>The single choke point is {@code ApiCallReportLogger}, which already sees every call's method, URL, request and response; it calls
 * {@link #onCall} after reporting the call.
 */
public final class SchemaValidationLog {

    private static final class State {
        final List<SchemaCallResult> results = new ArrayList<>();
        ApiValidationLevel level = ApiValidationLevel.BLOCKING;
        boolean refusalScenario;
    }

    private static final ThreadLocal<State> STATE = new ThreadLocal<>();

    private SchemaValidationLog() {}

    /** Starts collecting for this thread; the level is read once so a whole test is judged by one setting. */
    public static void begin() {
        begin(false);
    }

    /**
     * @param refusalScenario the test posts a spoiled request that the server must refuse: the refused call's request is shown with its
     *                        differences as EXPECTED (not failures) and its response is checked against the refusal-envelope schema
     */
    public static void begin(boolean refusalScenario) {
        State s = new State();
        s.level = ValidationSwitches.apiLevel();
        s.refusalScenario = refusalScenario;
        STATE.set(s);
    }

    /** Stops collecting and drops anything not yet rendered. */
    public static void end() {
        STATE.remove();
    }

    public static boolean isActive() {
        return STATE.get() != null;
    }

    public static ApiValidationLevel level() {
        State s = STATE.get();
        return s == null ? ValidationSwitches.apiLevel() : s.level;
    }

    /** Validates one finished call (request body when there is one, then the response) and records both sides. No-op unless {@link #begin()} was called. */
    public static void onCall(String callLabel, String method, String url, String requestText, String responseText, int status) {
        State s = STATE.get();
        if (s == null) return;
        // In a refusal scenario the refused call (and only it) is judged as a refusal: its request was spoiled on purpose, its response is an error envelope.
        // A failed login (HTTP 400 invalid_grant, e.g. "already logged in" before the KillUser retry) is a defined answer of the token endpoint in any test.
        boolean loginCall = ApiSchemaValidator.keyOf(method, url, "response").startsWith("POST_WebAPI_token");
        boolean refusedCall = (s.refusalScenario || loginCall) && isRefusal(responseText, status);
        boolean spoiledRequest = s.refusalScenario && refusedCall && !loginCall;
        if (requestText != null && !requestText.isBlank() && looksLikeJson(requestText)) {
            s.results.add(ApiSchemaValidator.validate(callLabel, ApiSchemaValidator.keyOf(method, url, "request"), "Request", requestText, s.level, spoiledRequest));
        }
        String responseKey = ApiSchemaValidator.keyOf(method, url, "response") + (refusedCall ? ".refusal" : "");
        s.results.add(ApiSchemaValidator.validate(callLabel, responseKey, refusedCall ? "Response (refusal)" : "Response", responseText, s.level));
    }

    /**
     * True for an HTTP error, or a body that says it failed. Live (run 20261117_130617) a refused create answers with PascalCase keys and no
     * {@code success} at all ({@code {"Status":1,...,"Error":{...}}}), while other endpoints use {@code "success":false}: so a non-zero
     * Status/status or an Error/error object also counts.
     */
    static boolean isRefusal(String responseText, int status) {
        if (status >= 400) return true;
        if (responseText == null || responseText.isBlank()) return false;
        try {
            com.fasterxml.jackson.databind.JsonNode root = new com.fasterxml.jackson.databind.ObjectMapper().readTree(responseText);
            if (root == null || !root.isObject()) return false;
            if (root.path("success").isBoolean() && !root.path("success").asBoolean()) return true;
            for (String k : new String[]{"status", "Status"}) {
                if (root.path(k).isNumber() && root.path(k).asInt() != 0) return true;
            }
            for (String k : new String[]{"error", "Error"}) {
                if (root.path(k).isObject()) return true;
            }
            return false;
        } catch (Exception notJson) {
            return false;
        }
    }

    /** Test hook for {@link #isRefusal}. */
    public static boolean isRefusalForTest(String responseText, int status) {
        return isRefusal(responseText, status);
    }

    /** The results recorded so far, in call order (a copy). */
    public static List<SchemaCallResult> results() {
        State s = STATE.get();
        return s == null ? List.of() : new ArrayList<>(s.results);
    }

    /** One message per failed check that is blocking at the configured level (WARN rows are not included). */
    public static List<String> blockingFailures() {
        List<String> out = new ArrayList<>();
        for (SchemaCallResult r : results()) {
            for (SchemaCheck c : r.checks()) {
                if (c.status() == SchemaCheck.Status.FAIL) {
                    out.add("Schema " + r.call() + " " + r.side().toLowerCase() + " / " + c.path() + " (" + c.checkType() + "): expected " + c.expected() + ", got " + c.actual());
                }
            }
        }
        return out;
    }

    private static boolean looksLikeJson(String t) {
        String x = t.trim();
        return x.startsWith("{") || x.startsWith("[");
    }
}
