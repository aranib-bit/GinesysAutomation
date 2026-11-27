package com.gsl.reports;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.response.Response;

/**
 * Logs every API call made through {@code ApiClient} to the Extent Report as a bordered
 * Field|Value table (reusing {@link ReportLogger#infoLabeledTable}, the same renderer "Actual
 * Results" already uses) — Method/URL/Payload/Response, with a "(NNNms)" duration suffix on the
 * label, same style as the existing "Actual Results (360ms)" business-data blocks.
 *
 * <p>Calls made during backfill (see {@code ArVoucherApiClient}, {@code ItemApiClient},
 * {@code GrcApiClient}, {@code DcApiClient}, {@code ServiceInvoiceAdhocApiClient}) each wrap their
 * call to this logger in a {@link StepExecutor#call(String, StepExecutor.StepSupplier)} node named
 * for that specific call (e.g. "Get Sub Ledger Details for AR Voucher") — the node itself is the
 * per-call sub-section, so this class only renders the Method/URL table and Payload/Response
 * collapsibles, with no heading of its own.
 */
public final class ApiCallReportLogger {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ApiCallReportLogger() {}

    /**
     * Logs one API call's Method/URL table plus collapsible Payload/Response bodies to the
     * current Extent test — see this class's own Javadoc for how call-sites are expected to wrap
     * this in their own {@link StepExecutor#call} node.
     *
     * @param requestBody the call's request payload — a {@code String} is used as-is, any other
     *                     object is serialized to JSON; {@code null} renders as {@code (none)}
     */
    public static void logCall(String method, String url, Object requestBody, Response response, long durationMs) {
        String requestText = requestBody != null ? toJsonString(requestBody) : null;
        render(method, url, requestText, response.getBody().asString(), response.statusCode(), durationMs);
    }

    /**
     * Same rendering for calls whose bodies are already prepared (e.g. auth calls whose tokens/password must be redacted): identical label,
     * Method/URL table and collapsible Payload/Response as every other call, so Create Token looks like all the rest.
     */
    public static void logCall(String method, String url, String payloadText, String responseText, int status, long durationMs) {
        render(method, url, payloadText, responseText, status, durationMs);
    }

    private static void render(String method, String url, String requestText, String responseText, int status, long durationMs) {
        String path = ApiCallSequence.pathOf(url);
        int seq = ApiCallSequence.next(method, path);
        String[][] table = {
            {"Field", "Value"},
            {"Method", method},
            {"URL", url},
        };
        ReportLogger.infoLabeledTable("#" + seq + " " + method + " " + path + " (" + durationMs + "ms, HTTP " + status + ")", table);

        if (responseText == null) responseText = "";
        boolean failed = status >= 400 || com.gsl.api.core.ApiEnvelope.containsSuccessFalse(responseText);
        int max = 20000, items = 5;
        try {
            com.gsl.config.ReportConfig rc = com.gsl.config.ConfigFactory.getReportConfig();
            max = failed ? rc.apiBodyMaxCharsOnFailure() : rc.apiBodyMaxChars();
            items = rc.apiBodyArrayItems();
        } catch (Exception ignored) {
            // config unavailable: keep the defaults, a reporting problem must not fail a test
        }
        if ((requestText != null && requestText.length() > max) || responseText.length() > max) {
            int logMax = 20000;
            try {
                logMax = com.gsl.config.ConfigFactory.getReportConfig().apiLogBodyMaxChars();
            } catch (Exception ignored) {
                // config unavailable: keep the default
            }
            String logged = responseText;
            if (!failed && logMax > 0 && responseText.length() > logMax) {
                logged = responseText.substring(0, logMax) + " ...[truncated in log: " + (responseText.length() - logMax)
                        + " more chars; report.api.log.body.max.chars=" + logMax + "]";
            }
            com.gsl.utils.Log.debug("[ApiCallReportLogger] {} {} body trimmed in report: request {} chars, response {} chars. Response: {}",
                    method, url, requestText == null ? 0 : requestText.length(), responseText.length(), logged);
        }
        String payloadBlock = requestText != null
                ? NetworkExtentLogger.jsonBlock(ReportBodyTrimmer.trim(requestText, max, items))
                : "<i>(none)</i>";
        String responseBlock = NetworkExtentLogger.jsonBlock(ReportBodyTrimmer.trim(responseText, max, items));
        ReportLogger.infoHtml(
                NetworkExtentLogger.collapsible("Payload", payloadBlock, "#555")
                        + NetworkExtentLogger.collapsible("Response", responseBlock, "#555"));
        // Schema validation of this call's request/response (only for a test that opted in with SchemaValidationLog.begin()).
        com.gsl.api.validator.schema.SchemaValidationLog.onCall("#" + seq + " " + method + " " + path, method, url, requestText, responseText, status);
    }

    private static String toJsonString(Object value) {
        if (value instanceof String) {
            return (String) value;
        }
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }
}
