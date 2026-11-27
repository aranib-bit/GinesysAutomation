package com.gsl.infrastructure.storage.attachment;

import com.gsl.api.core.ApiSessionBundle;
import com.gsl.api.core.ApiSessionFactory;
import com.gsl.config.ConfigFactory;
import com.gsl.config.StorageConfig;
import com.gsl.infrastructure.storage.path.AttachmentStorageCategory;
import io.restassured.RestAssured;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Read-only access to what the ERP itself reports about a saved voucher's attachments, for runs without a database ({@code db.available=no}).
 * Shapes taken from a browser capture (HAR, 2026-11-28):
 * <ul>
 *   <li>voucher code from its number: {@code POST /Finance/api/vouchers/<segment>} (the list the voucher grid uses; items carry {@code code} and {@code voucherNumber});</li>
 *   <li>stored attachments: {@code GET /Finance/api/vouchers/<segment>/rootview?code=} - {@code result.attachment.files[] = {code, fileName, fileSize, fileType, status}},
 *       where {@code fileName} is the key inside the tenant folders ({@code <TYPE>/<entry_code>/<epoch>/<name>});</li>
 *   <li>tenant ids: {@code GET /ginesysapi/api/admin/LicenseManager/licensedetail} - {@code result.enterpriseId}, {@code result.instanceId}.</li>
 * </ul>
 * Each call runs on a short-lived WEBAPI session (own pool user, logged out afterwards), never on the UI's session. The parsing is pure and unit-tested.
 */
public final class ErpAttachmentApi {

    private ErpAttachmentApi() {}

    /** The list/rootview path segment of a voucher document type ({@code AP_VOUCHER} to {@code apvouchers}); null when not a supported voucher. */
    public static String segmentFor(String documentType) {
        if (documentType == null) return null;
        return switch (documentType.toUpperCase()) {
            case "AP_VOUCHER" -> "apvouchers";
            case "AR_VOUCHER" -> "arvouchers";
            case "GV_VOUCHER" -> "generalvouchers";
            default -> null;
        };
    }

    // ---- pure parsing (public for unit tests) ------------------------------------------------------------------------------------------

    /** The {@code code} of the list item whose {@code voucherNumber} equals {@code voucherNumber}; null when absent. */
    public static Long parseVoucherCode(String listJson, String voucherNumber) {
        List<Map<String, Object>> items = JsonPath.from(listJson).getList("result.items");
        if (items == null) return null;
        for (Map<String, Object> item : items) {
            Object number = item.get("voucherNumber");
            if (number != null && voucherNumber.equalsIgnoreCase(String.valueOf(number)) && item.get("code") != null) {
                return ((Number) item.get("code")).longValue();
            }
        }
        return null;
    }

    /** The attachments of a rootview response as ERP metadata (without tenant ids). */
    public static List<AttachmentMetadata> parseAttachments(String rootviewJson, long voucherCode) {
        List<Map<String, Object>> files = JsonPath.from(rootviewJson).getList("result.attachment.files");
        List<AttachmentMetadata> out = new ArrayList<>();
        if (files == null) return out;
        for (Map<String, Object> f : files) {
            String key = String.valueOf(f.get("fileName"));
            Object size = f.get("fileSize");
            out.add(AdmAttachedFilesMetadataRepository.map(key, f.get("code") == null ? null : ((Number) f.get("code")).longValue(), null,
                    String.valueOf(voucherCode), f.get("fileType") == null ? null : String.valueOf(f.get("fileType")),
                    size == null ? null : ((Number) size).longValue()));
        }
        return out;
    }

    /** {enterpriseId, instanceId} of a license-detail response; either may be null. */
    public static String[] parseTenantIds(String licenseJson) {
        JsonPath p = JsonPath.from(licenseJson);
        return new String[]{p.getString("result.enterpriseId"), p.getString("result.instanceId")};
    }

    // ---- live calls (a throwaway WEBAPI session each) -----------------------------------------------------------------------------------

    /** The voucher's code from its number, or null when the list does not show it. */
    public static Long findVoucherCode(String segment, String voucherNumber) {
        StorageConfig cfg = ConfigFactory.getStorageConfig();
        return ApiSessionFactory.withWebApiSession(s -> {
            String body = "{\"connectedSite\":" + cfg.apiConnectedSite() + ",\"connectedUser\":" + userCode(s) + ",\"ConnectedSiteOUCode\":" + cfg.apiConnectedOu()
                    + ",\"workDate\":\"" + LocalDate.now() + "T00:00:00\",\"page\":1,\"start\":0,\"limit\":50,"
                    + "\"sort\":\"voucherDate DESC,voucherNumber DESC\"}";
            Response r = RestAssured.given().spec(s.getBaseSpec()).contentType("application/json").body(body)
                    .post(financeBase() + "/vouchers/" + segment);
            return r.statusCode() >= 400 ? null : parseVoucherCode(r.asString(), voucherNumber);
        });
    }

    /** The attachments the ERP lists for the voucher, with tenant ids filled from the chain. */
    public static List<AttachmentMetadata> fetchAttachments(String segment, long voucherCode) {
        StorageConfig cfg = ConfigFactory.getStorageConfig();
        List<AttachmentMetadata> rows = ApiSessionFactory.withWebApiSession(s -> {
            Response r = RestAssured.given().spec(s.getBaseSpec()).queryParam("code", voucherCode).queryParam("connectedOUCode", cfg.apiConnectedOu())
                    .queryParam("connectedUserCode", userCode(s)).get(financeBase() + "/vouchers/" + segment + "/rootview");
            if (r.statusCode() >= 400) throw new IllegalStateException("rootview returned HTTP " + r.statusCode());
            return parseAttachments(r.asString(), voucherCode);
        });
        String[] ids = TenantIds.resolve();
        return rows.stream().map(m -> m.toBuilder().enterpriseId(ids[0]).instanceId(ids[1]).build()).toList();
    }

    /** {enterpriseId, instanceId} from the license API (admin call); {null, null} when unavailable. */
    public static String[] fetchTenantIds() {
        return ApiSessionFactory.withWebApiSession(s -> {
            String root = ConfigFactory.getApiConfig().webApiBaseUri().replaceAll("(?i)/WebAPI/?$", "");
            Response r = RestAssured.given().spec(s.getBaseSpec()).get(root + "/ginesysapi/api/admin/LicenseManager/licensedetail");
            return r.statusCode() >= 400 ? new String[]{null, null} : parseTenantIds(r.asString());
        });
    }

    private static String financeBase() {
        return ConfigFactory.getApiConfig().financeApiBaseUri();
    }

    /** The session user's numeric id (the JWT's name identifier, the ERP's connected user code). */
    private static String userCode(ApiSessionBundle s) {
        return s.getUserId();
    }

    static AttachmentStorageCategory category() {
        return AttachmentStorageCategory.DOCUMENT_FINAL;
    }
}
