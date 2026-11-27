package com.gsl.reports;

/**
 * Numbers the API calls of one test in the order they are reported ("#1 POST /x"), and remembers the latest one so a data-flow entry
 * can point at the call that produced a value. Thread-local, and restarted whenever the thread begins a different Extent test, so
 * parallel tests never share or inherit numbers.
 */
public final class ApiCallSequence {

    private static final class State {
        Object test;
        int count;
        String last = "";
    }

    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);

    private ApiCallSequence() {}

    /** Registers a call and returns its 1-based number within the current test. */
    static int next(String method, String path) {
        State s = STATE.get();
        Object current = ExtentManager.hasTest() ? ExtentManager.getExtentTest() : null;
        if (s.test != current) {
            s.test = current;
            s.count = 0;
            s.last = "";
        }
        s.count++;
        s.last = "#" + s.count + " " + method + " " + path;
        return s.count;
    }

    /** The latest reported call of this test, e.g. "#3 GET /vouchers/ledgers"; empty before any call. */
    public static String last() {
        return STATE.get().last;
    }

    /** Path (and query) of a URL; a value that is not an absolute URL is returned unchanged. */
    static String pathOf(String url) {
        if (url == null) return "";
        if (!url.startsWith("http://") && !url.startsWith("https://")) return url;
        try {
            java.net.URI u = java.net.URI.create(url);
            String path = u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath();
            return u.getRawQuery() == null ? path : path + "?" + u.getRawQuery();
        } catch (IllegalArgumentException e) {
            return url;
        }
    }
}
