package com.gsl.config;

import org.aeonbits.owner.Config;
import org.aeonbits.owner.Config.DefaultValue;
import org.aeonbits.owner.Config.Key;

/**
 * Scalar settings of the cloud-storage attachment validation (see {@code docs/modules/finance/CLOUD_STORAGE_VALIDATION_GUIDE.md}). The keyed parts
 * (profiles, namespaces, path templates: {@code storage.profile.<name>.*}) are read by {@code StorageConfigLoader} from the same files. Secrets are
 * NEVER here: credentials come through {@link Secrets} (environment variable, -D, or the gitignored secrets.local.properties).
 *
 * <p>Sources (first wins): system properties, {@code env/<env>/storage.properties}, {@code config/storage.properties}.
 */
@Config.LoadPolicy(Config.LoadType.MERGE)
@Config.Sources({
        "system:properties",
        "file:${user.dir}/src/test/resources/env/${env}/storage.properties",
        "file:${user.dir}/src/test/resources/config/storage.properties"
})
public interface StorageConfig extends Config {

    /** Master switch for the object-level check (yes/no/true/false). Off by default: the DB-row check is unchanged. */
    @Key("storage.enabled")
    @DefaultValue("no")
    String enabled();

    /** Name of the active profile (a {@code storage.profile.<name>.*} group). */
    @Key("storage.profile")
    @DefaultValue("")
    String activeProfile();

    /** EXISTS_ONLY, METADATA, FULL_INTEGRITY or FORMAT_VALIDATION. */
    @Key("storage.validation.mode")
    @DefaultValue("FULL_INTEGRITY")
    String validationMode();

    @Key("storage.validation.timeout.seconds")
    @DefaultValue("60")
    int timeoutSeconds();

    @Key("storage.validation.retry.count")
    @DefaultValue("3")
    int retryCount();

    @Key("storage.validation.retry.interval.millis")
    @DefaultValue("1000")
    long retryIntervalMillis();

    /** Compare the downloaded SHA-256 with the pre-upload fingerprint. */
    @Key("storage.validation.verify.source.checksum")
    @DefaultValue("true")
    boolean verifySourceChecksum();

    /** Run the optional file-format validators on the downloaded bytes. */
    @Key("storage.validation.verify.file.format")
    @DefaultValue("false")
    boolean verifyFileFormat();

    /** A -Dstorage.provider override is honoured only when this is true; otherwise the profile's provider is authoritative. */
    @Key("storage.allow.provider.override")
    @DefaultValue("false")
    boolean allowProviderOverride();

    /** Optional approved override of the active profile's provider (see {@link #allowProviderOverride()}). */
    @Key("storage.provider")
    @DefaultValue("")
    String providerOverride();

    /** Fixed enterprise id of this ERP instance (the first folder of every stored object). Blank = read from gateway.packdef (DB) or the license API. */
    @Key("storage.tenant.enterprise.id")
    @DefaultValue("")
    String tenantEnterpriseId();

    /** Fixed instance id of this ERP instance (the second folder). Blank = read from gateway.packdef (DB) or the license API. */
    @Key("storage.tenant.instance.id")
    @DefaultValue("")
    String tenantInstanceId();

    /** Site code the voucher-list call is scoped to when the DB is off ({@code connectedSite} of the grid request). */
    @Key("storage.api.connected.site")
    @DefaultValue("1")
    int apiConnectedSite();

    /** Organisational-unit code of the rootview / list calls when the DB is off. */
    @Key("storage.api.connected.ou")
    @DefaultValue("1")
    int apiConnectedOu();

    /** Where the object's location comes from: AUTO (DB when db.available=yes, else the ERP API), DB, or API (forces the DB-free route even with a DB). */
    @Key("storage.location.source")
    @DefaultValue("AUTO")
    String locationSource();
}
