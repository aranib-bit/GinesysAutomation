package com.gsl.api.core;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;

/**
 * Cheap reads of the {@code success} flag of an API response envelope. Some responses are very large (the AR pending-document list is about 11 MB);
 * parsing them into a tree, or copying them to strip whitespace, once per call is what made parallel API runs CPU-bound. These helpers never build a
 * tree and never copy the body.
 */
public final class ApiEnvelope {

    private static final JsonFactory JSON = new JsonFactory();

    private ApiEnvelope() {}

    /**
     * The top-level {@code success} value: TRUE/FALSE, or null when the body is not a JSON object or has no boolean {@code success}. Streams the body and
     * skips every nested value without materialising it.
     */
    public static Boolean topLevelSuccess(String body) {
        if (body == null || body.isEmpty()) return null;
        try (JsonParser p = JSON.createParser(body)) {
            if (p.nextToken() != JsonToken.START_OBJECT) return null;
            while (p.nextToken() == JsonToken.FIELD_NAME) {
                String name = p.currentName();
                JsonToken v = p.nextToken();
                if ("success".equals(name)) {
                    return v == JsonToken.VALUE_TRUE ? Boolean.TRUE : v == JsonToken.VALUE_FALSE ? Boolean.FALSE : null;
                }
                p.skipChildren();
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    /** True when {@code "success"} is followed (ignoring whitespace) by {@code :} and {@code false} anywhere in the text - no copy of the body. */
    public static boolean containsSuccessFalse(String text) {
        if (text == null) return false;
        final String key = "\"success\"";
        int from = 0;
        while ((from = text.indexOf(key, from)) >= 0) {
            int i = skipWs(text, from + key.length());
            if (i < text.length() && text.charAt(i) == ':') {
                i = skipWs(text, i + 1);
                if (text.startsWith("false", i)) return true;
            }
            from += key.length();
        }
        return false;
    }

    private static int skipWs(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return i;
    }
}
