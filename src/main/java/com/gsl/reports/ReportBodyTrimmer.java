package com.gsl.reports;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;

import java.util.Iterator;
import java.util.Map;

/**
 * Keeps an API call's request/response body small enough to show in the Extent report. A pending-documents lookup returns hundreds of records of ~60 fields
 * each; rendering all of them made a report of 11 tests 66 MB and impossible to open. This limits what is DISPLAYED only; the caller still has the full
 * body, and the log file keeps it.
 *
 * <p>A body at or under the limit is returned untouched. A larger JSON body keeps every scalar and object field but each array is cut to its first N
 * elements followed by a visible "[... M more items trimmed]" marker, so the reader still sees how many records came back. If that is still over the limit,
 * or the body is not JSON, it is cut at the limit with a marker. A limit of 0 (or less) means unlimited. Pure logic, unit-testable.
 */
public final class ReportBodyTrimmer {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ReportBodyTrimmer() {}

    public static String trim(String body, int maxChars, int arrayItems) {
        if (body == null || maxChars <= 0 || body.length() <= maxChars) return body;
        String reduced = body;
        try {
            JsonNode root = MAPPER.readTree(body);
            if (root != null && (root.isObject() || root.isArray())) {
                trimArrays(root, Math.max(1, arrayItems));
                reduced = MAPPER.writeValueAsString(root);
            }
        } catch (Exception notJson) {
            // fall through to the plain cut below
        }
        if (reduced.length() <= maxChars) return reduced;
        return reduced.substring(0, maxChars) + "\n[truncated: showing " + maxChars + " of " + reduced.length() + " characters]";
    }

    private static void trimArrays(JsonNode node, int keep) {
        if (node.isArray()) {
            ArrayNode array = (ArrayNode) node;
            int total = array.size();
            for (JsonNode child : array) trimArrays(child, keep);
            if (total > keep) {
                while (array.size() > keep) array.remove(array.size() - 1);
                array.add(TextNode.valueOf("[... " + (total - keep) + " more items trimmed: showing " + keep + " of " + total + "]"));
            }
        } else if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            Iterator<Map.Entry<String, JsonNode>> fields = object.fields();
            while (fields.hasNext()) trimArrays(fields.next().getValue(), keep);
        }
    }
}
