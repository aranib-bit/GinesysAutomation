package com.gsl.infrastructure.storage.attachment;

import com.gsl.config.ConfigFactory;
import com.gsl.config.StorageConfig;
import com.gsl.database.DatabaseManager;
import com.gsl.database.DbAvailability;

/**
 * The ERP instance's {enterpriseId, instanceId} (the two folders in front of every stored object), resolved once per JVM, first source that has both:
 * 1) the environment's {@code storage.tenant.enterprise.id} / {@code storage.tenant.instance.id}; 2) {@code gateway.packdef} (DB runs);
 * 3) the license API (admin call). Missing values are returned as null so the path template reports a clear error instead of guessing.
 */
public final class TenantIds {

    private static volatile String[] cached;

    private TenantIds() {}

    public static String[] resolve() {
        String[] c = cached;
        if (c != null) return c;
        c = compute();
        if (c[0] != null && c[1] != null) cached = c;
        return c;
    }

    private static String[] compute() {
        StorageConfig cfg = ConfigFactory.getStorageConfig();
        String ent = blankToNull(cfg.tenantEnterpriseId());
        String ins = blankToNull(cfg.tenantInstanceId());
        if (ent != null && ins != null) return new String[]{ent, ins};
        if (!"API".equalsIgnoreCase(String.valueOf(cfg.locationSource()).trim()) && DbAvailability.isAvailable()) {
            String[] db = fromDb();
            if (db[0] != null && db[1] != null) return db;
        }
        try {
            String[] api = ErpAttachmentApi.fetchTenantIds();
            return new String[]{ent != null ? ent : api[0], ins != null ? ins : api[1]};
        } catch (RuntimeException e) {
            return new String[]{ent, ins};
        }
    }

    static String[] fromDb() {
        return DatabaseManager.getJdbi().withHandle(h -> h.createQuery("select enterprise_id, instance_id from gateway.packdef limit 1")
                .map((rs, ctx) -> new String[]{rs.getString("enterprise_id"), rs.getString("instance_id")}).findFirst()
                .orElse(new String[]{null, null}));
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }
}
