package com.gsl.infrastructure.storage.attachment;

import com.gsl.api.core.ApiSessionFactory;
import com.gsl.config.ConfigFactory;
import io.restassured.RestAssured;
import io.restassured.response.Response;

/**
 * Downloads a SAVED attachment the way the ERP's own grid does (shape from a browser capture, HAR 2026-11-28):
 * {@code POST <WebAPI>/api/Utility/DownloadFile} with the form field {@code input={"fileName":<stored key>,"code":<row code>,"timestamp":<epoch seconds>}},
 * answering the file bytes ({@code application/octet-stream}). Runs on a short-lived WEBAPI session (own pool user, logged out afterwards), so it needs
 * no browser, no download folder and no cloud credentials, and reads exactly the bytes the application serves for that row.
 */
public final class AttachmentDownloadApi {

    private AttachmentDownloadApi() {}

    /** The {@code input} form value for one stored attachment (pure; the key's quotes and backslashes are escaped). */
    public static String buildInput(String storedKey, long rowCode, long epochSeconds) {
        return "{\"fileName\":\"" + storedKey.replace("\\", "\\\\").replace("\"", "\\\"") + "\",\"code\":" + rowCode + ",\"timestamp\":" + epochSeconds + "}";
    }

    /** The bytes the application returns for the stored row; throws with the HTTP status when it answers an error (never returns an error body as a file). */
    public static byte[] download(String storedKey, long rowCode) {
        String url = ConfigFactory.getApiConfig().webApiBaseUri() + "/api/Utility/DownloadFile";
        return ApiSessionFactory.withWebApiSession(s -> {
            Response r = RestAssured.given().spec(s.getBaseSpec()).contentType("application/x-www-form-urlencoded; charset=UTF-8")
                    .formParam("input", buildInput(storedKey, rowCode, System.currentTimeMillis() / 1000)).post(url);
            if (r.statusCode() >= 400) {
                throw new IllegalStateException("DownloadFile returned HTTP " + r.statusCode() + " for attachment code " + rowCode);
            }
            return r.asByteArray();
        });
    }
}
