package com.gsl.api.validator;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

/**
 * What an API call answered, kept as plain values so a test can assert on it explicitly: the HTTP status, the raw body and how
 * long the call took. Built from a RestAssured {@link Response} (the {@code *RawExpectFailure} client methods, which never throw on
 * a refusal) or, in unit tests, from literals with {@link #of(int, String, long)}.
 *
 * <p>Opt-in: nothing in the existing clients returns this, and no existing caller changes.
 */
public record ApiResult(int status, String body, long durationMs) {

    public static ApiResult from(Response response) {
        return new ApiResult(response.statusCode(), response.asString(), response.time());
    }

    public static ApiResult of(int status, String body, long durationMs) {
        return new ApiResult(status, body, durationMs);
    }

    /** The value at {@code path} (RestAssured JsonPath syntax, e.g. {@code result.docScheme}) as text, or {@code null} when the body is not JSON or the path is absent. */
    public String jsonString(String path) {
        Object v = jsonValue(path);
        return v == null ? null : String.valueOf(v);
    }

    /** The raw value at {@code path}, or {@code null} when the body is not JSON or the path is absent. */
    public Object jsonValue(String path) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return JsonPath.from(body).get(path);
        } catch (RuntimeException notJson) {
            return null;
        }
    }
}
