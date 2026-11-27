package com.gsl.config;

import org.aeonbits.owner.Config;

/**
 * Document-attachment test behaviour. Read from {@code attachment.properties} (env folder wins),
 * overridable per run with {@code -Dkey=value}. Run-level switches: per-scenario Excel/DB/API
 * columns are a documented follow-up (see docs/modules/finance/ATTACHMENT_FRAMEWORK_GUIDE.md).
 */
@Config.LoadPolicy(Config.LoadType.MERGE)
@Config.Sources({
        "system:properties",
        "file:${user.dir}/src/test/resources/env/${env}/attachment.properties",
        "file:${user.dir}/src/test/resources/config/attachment.properties"
})
public interface AttachmentConfig extends Config {


    /** File format to generate: TXT, PNG... (see FileFormat). */
    @Key("attachment.file.format")
    @DefaultValue("TXT")
    String fileFormat();

    @Key("attachment.content.profile")
    @DefaultValue("MULTI_LINE_TEXT")
    String contentProfile();

    @Key("attachment.record.count")
    @DefaultValue("5")
    int recordCount();

    /** Fixed seed for reproducible content; 0 = derive from the clock and log it. */
    @Key("attachment.random.seed")
    @DefaultValue("0")
    long randomSeed();

    /** BASIC_UPLOAD | PERSISTENCE | FULL_BACKEND - checks run after Save are STORAGE only. */
    @Key("attachment.validation.profile")
    @DefaultValue("FULL_BACKEND")
    String validationProfile();

    /** Default storage verifier: DB_TABLE (admattached_files) or AZURE_BLOB (not implemented yet). */
    @Key("attachment.storage.mode")
    @DefaultValue("DB_TABLE")
    String storageMode();

    /** Expected admattached_files.entry_type for AP vouchers; blank = not asserted (only logged). */
    @Key("attachment.entrytype.ap")
    @DefaultValue("")
    String entryTypeAp();

    /** Expected admattached_files.entry_type for AR vouchers; blank = not asserted (only logged). */
    @Key("attachment.entrytype.ar")
    @DefaultValue("")
    String entryTypeAr();

    /** Expected admattached_files.entry_type for General Vouchers; blank = not asserted (only logged). */
    @Key("attachment.entrytype.gv")
    @DefaultValue("")
    String entryTypeGv();

    /** Document type for PDF/image output: AUTO (by payment mode) or an AttachmentType name. Per page: attachment.doctype.ap / .ar / .gv. */
    @Key("attachment.doctype")
    @DefaultValue("AUTO")
    String docType();

    @Key("attachment.doctype.ap")
    @DefaultValue("")
    String docTypeAp();

    @Key("attachment.doctype.ar")
    @DefaultValue("")
    String docTypeAr();

    @Key("attachment.doctype.gv")
    @DefaultValue("")
    String docTypeGv();

    /** Draw a QR code on documents that carry one. */
    /** Per-scenario document types as {@code LABEL=TYPE;LABEL=TYPE} (label = the data row's scenario label). Beats the per-page and global settings. */
    @Key("attachment.doctype.scenario")
    @DefaultValue("")
    String docTypeByScenario();

    /** What the tagged attachment test does: SINGLE (one file, default) or MULTI (create window: add three, remove one, upload one name twice
     *  with different content - the application keeps both rows; edit window: add, remove, re-add the same name, remove one existing file). */
    @Key("attachment.scenario")
    @DefaultValue("SINGLE")
    String scenario();

    @Key("attachment.qr.enabled")
    @DefaultValue("true")
    boolean qrEnabled();

    /** Make PNG/JPG documents look scanned (rotation, blur, noise, shadow, crop, paper texture). */
    @Key("attachment.scan.enabled")
    @DefaultValue("true")
    boolean scanEnabled();

    /** Maximum random page rotation in degrees (0 = none). */
    @Key("attachment.scan.rotation.max.degrees")
    @DefaultValue("2")
    double scanRotationMaxDegrees();

    @Key("attachment.scan.blur.enabled")
    @DefaultValue("true")
    boolean scanBlurEnabled();

    @Key("attachment.scan.blur.radius")
    @DefaultValue("1")
    int scanBlurRadius();

    @Key("attachment.scan.noise.enabled")
    @DefaultValue("true")
    boolean scanNoiseEnabled();

    /** Pixel noise amplitude as a fraction of 255. */
    @Key("attachment.scan.noise.level")
    @DefaultValue("0.03")
    double scanNoiseLevel();

    @Key("attachment.scan.shadow.enabled")
    @DefaultValue("true")
    boolean scanShadowEnabled();

    @Key("attachment.scan.crop.enabled")
    @DefaultValue("true")
    boolean scanCropEnabled();

    @Key("attachment.scan.texture.enabled")
    @DefaultValue("true")
    boolean scanTextureEnabled();

    /** JPEG compression quality 0.1-1.0. */
    @Key("attachment.scan.jpeg.quality")
    @DefaultValue("0.82")
    double scanJpegQuality();

    @Key("attachment.watermark.enabled")
    @DefaultValue("false")
    boolean watermarkEnabled();

    @Key("attachment.watermark.text")
    @DefaultValue("COPY")
    String watermarkText();

    /** Code 128 barcode of the document number on documents that carry one. */
    @Key("attachment.barcode.enabled")
    @DefaultValue("true")
    boolean barcodeEnabled();

    /** Raster resolution for PNG/JPG output. */
    @Key("attachment.render.dpi")
    @DefaultValue("150")
    int renderDpi();

    /** Draw a synthetic company logo on the document header. */
    @Key("attachment.logo.enabled")
    @DefaultValue("true")
    boolean logoEnabled();

    /** Draw a synthetic signature above the authorised-signatory line. */
    @Key("attachment.signature.enabled")
    @DefaultValue("true")
    boolean signatureEnabled();

    /** Page size for PDF/image output: A4, A5 or LETTER. */
    @Key("attachment.page.size")
    @DefaultValue("A4")
    String pageSize();

    @Key("attachment.keep.files.on.failure")
    @DefaultValue("true")
    boolean keepFilesOnFailure();
}
