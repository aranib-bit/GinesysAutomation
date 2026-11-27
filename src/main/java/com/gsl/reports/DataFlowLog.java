package com.gsl.reports;

import java.util.ArrayList;
import java.util.List;

/**
 * Records, for one API test, which value was taken from which API response and where it was used afterwards, then renders that as one
 * "Data flow" table — so a reader follows the flow (user context → site → doc scheme → ledger → payload field …) instead of reading a pile of calls.
 * Thread-local: every test thread has its own list, started fresh by {@link #start()}.
 */
public final class DataFlowLog {

    /** One value: what it is, its value, the call and JSON path that produced it, and where it was used. */
    public record Flow(String name, String value, String obtainedFrom, String usedIn) {}

    private static final ThreadLocal<List<Flow>> FLOWS = ThreadLocal.withInitial(ArrayList::new);

    private DataFlowLog() {}

    /** Begins a new flow for the current test, dropping anything left from an earlier one. */
    public static void start() {
        FLOWS.get().clear();
    }

    /**
     * @param obtainedFrom the producing call, e.g. {@code ApiCallSequence.last()} + " · result.items[].siteCode"
     * @param usedIn       where the value went: payload field(s) and/or the later call whose query it fed
     */
    public static void record(String name, Object value, String obtainedFrom, String usedIn) {
        FLOWS.get().add(new Flow(name, value == null ? "—" : String.valueOf(value), obtainedFrom == null ? "" : obtainedFrom, usedIn));
    }

    /** Shorthand for a value taken from the most recently reported call. */
    public static void recordFromLastCall(String name, Object value, String jsonPath, String usedIn) {
        String call = ApiCallSequence.last();
        record(name, value, (call.isEmpty() ? "" : call + " · ") + jsonPath, usedIn);
    }

    /** The recorded flows, oldest first (a copy). */
    public static List<Flow> flows() {
        return new ArrayList<>(FLOWS.get());
    }

    /** The table rows (header first): {@code # | Value | Data | Obtained from | Used in}. */
    public static String[][] table(List<Flow> flows) {
        String[][] t = new String[flows.size() + 1][5];
        t[0] = new String[]{"#", "Value", "Data", "Obtained from (API call · JSON path)", "Used in (request field / later call)"};
        for (int i = 0; i < flows.size(); i++) {
            Flow f = flows.get(i);
            t[i + 1] = new String[]{String.valueOf(i + 1), escape(f.name()), escape(f.value()), escape(f.obtainedFrom()), escape(f.usedIn())};
        }
        return t;
    }

    /** Renders the "Data flow" table on the current Extent test (no-op when nothing was recorded) and clears the list. */
    public static void render() {
        List<Flow> flows = flows();
        FLOWS.get().clear();
        if (flows.isEmpty() || !ExtentManager.hasTest()) return;
        ReportLogger.infoLabeledTable("Data flow — what was taken from each API response and where it was used", table(flows));
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
