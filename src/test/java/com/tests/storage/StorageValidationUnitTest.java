package com.tests.storage;

import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.storage.ObjectStorageVerifier;
import com.gsl.attachment.validation.AttachmentCheckResult;
import com.gsl.config.StorageConfig;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.GeneratedFile;
import com.gsl.infrastructure.storage.StorageRuntime;
import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.attachment.AdmAttachedFilesMetadataRepository;
import com.gsl.infrastructure.storage.attachment.AttachmentMetadata;
import com.gsl.infrastructure.storage.attachment.UploadArtifactFingerprint;
import com.gsl.infrastructure.storage.config.StorageConfigLoader;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.config.StorageProviderType;
import com.gsl.infrastructure.storage.factory.StorageClientManager;
import com.gsl.infrastructure.storage.factory.StorageProviderRegistry;
import com.gsl.infrastructure.storage.integrity.FileFormatValidator;
import com.gsl.infrastructure.storage.integrity.ObjectStorageValidationService;
import com.gsl.infrastructure.storage.integrity.ObjectStorageValidationService.Settings;
import com.gsl.infrastructure.storage.integrity.StorageValidationMode;
import com.gsl.infrastructure.storage.path.AttachmentLocationResolver;
import com.gsl.infrastructure.storage.path.AttachmentStorageCategory;
import com.gsl.infrastructure.storage.path.ObjectKeys;
import com.gsl.infrastructure.storage.path.TemplatePathStrategy;
import com.gsl.infrastructure.storage.providers.mock.InMemoryStorageProvider;
import com.gsl.infrastructure.storage.providers.mock.InMemoryStorageProviderFactory;
import com.gsl.infrastructure.storage.reporting.AttachmentStorageReportLogger;
import com.gsl.infrastructure.storage.result.SecretRedactor;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationResult;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;
import com.gsl.model.adm.AdmAttachedFile;
import com.gsl.utils.io.FileHashUtils;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Pure unit tests of the cloud-storage validation module: no cloud, no browser, no database. Run with -Denv=clone-staging. */
public class StorageValidationUnitTest {

    private static final byte[] BYTES = "attachment-content-0123456789".getBytes();
    private static final String SHA = FileHashUtils.sha256(BYTES);

    // ------------------------------------------------------------------ helpers

    private static StorageProfile profile() {
        return new StorageProfile("dev", StorageProviderType.AZURE_BLOB, "CONNECTION_STRING", Map.of("account.name", "acct"),
                Map.of("DOCUMENT_FINAL", "docs", "DOCUMENT_TEMP", "docs-temp", "DATA_IMPORT", ""),
                Map.of("document", new StorageProfile.PathRule("DOCUMENT_FINAL", "{storedObjectKey}"),
                        "five-level", new StorageProfile.PathRule("DOCUMENT_FINAL",
                                "{enterpriseId}/{instanceId}/{entryType}/{entryCode}/{timestamp}/{fileName}"),
                        "data-import", new StorageProfile.PathRule("DATA_IMPORT", "{importId}/{importType}/{fileName}")));
    }

    private static AttachmentMetadata meta() {
        return AttachmentMetadata.builder().attachmentId("120").entryType("VMP").entryCode("1190290").timestamp("1795779718")
                .fileName("AP_ATTACH_ace43bab.xlsx").storedObjectKey("VMP/1190290/1795779718/AP_ATTACH_ace43bab.xlsx").build();
    }

    private static StorageClientManager manager(InMemoryStorageProvider mem) {
        return new StorageClientManager(new StorageProviderRegistry(List.of(new InMemoryStorageProviderFactory(StorageProviderType.AZURE_BLOB, mem))),
                Map.of("dev", profile()));
    }

    private static StorageObjectLocation loc() {
        return new StorageObjectLocation("dev", "docs", "VMP/1190290/1795779718/AP_ATTACH_ace43bab.xlsx");
    }

    private static UploadArtifactFingerprint fingerprint() {
        return new UploadArtifactFingerprint("AP_ATTACH_ace43bab.xlsx", BYTES.length, SHA, "xlsx");
    }

    private static Settings settings(StorageValidationMode mode) {
        return new Settings(mode, 5, 2, 1, true);
    }

    private static StorageValidationResult run(InMemoryStorageProvider mem, UploadArtifactFingerprint fp, StorageValidationMode mode) {
        return new ObjectStorageValidationService(manager(mem)).validate("120", loc(), fp, settings(mode));
    }

    private static InMemoryStorageProvider withObject(byte[] bytes) {
        return new InMemoryStorageProvider().put(loc(), bytes, "application/octet-stream");
    }

    // ------------------------------------------------------------------ keys and paths

    @Test
    public void validKeysAreAcceptedUnchanged() {
        Assert.assertEquals(ObjectKeys.validate("VMP/1/2/f.xlsx"), "VMP/1/2/f.xlsx");
    }

    @Test
    public void malformedKeysAreRejected() {
        for (String bad : new String[]{"", "/lead/x", "a//b", "a/./b", "a/../b", "a\\b", "a/b\nc", null}) {
            try {
                ObjectKeys.validate(bad);
                Assert.fail("should reject: " + bad);
            } catch (StorageException.Configuration expected) {
                // ok
            }
        }
    }

    @Test
    public void storedKeyTemplateResolvesNamespaceAndKey() {
        StorageObjectLocation l = new TemplatePathStrategy("document").resolve(meta(), profile());
        Assert.assertEquals(l.namespace(), "docs");
        Assert.assertEquals(l.objectKey(), "VMP/1190290/1795779718/AP_ATTACH_ace43bab.xlsx");
        Assert.assertEquals(l.profileName(), "dev");
    }

    @Test
    public void fiveLevelTemplateNeedsEnterpriseAndInstance() {
        try {
            new TemplatePathStrategy("five-level").resolve(meta(), profile());
            Assert.fail("enterpriseId is empty in the ERP row");
        } catch (StorageException e) {
            Assert.assertEquals(e.status(), StorageValidationStatus.PATH_MISMATCH);
        }
        AttachmentMetadata full = meta().toBuilder().enterpriseId("ENT").instanceId("INS").build();
        Assert.assertEquals(new TemplatePathStrategy("five-level").resolve(full, profile()).objectKey(),
                "ENT/INS/VMP/1190290/1795779718/AP_ATTACH_ace43bab.xlsx");
    }

    @Test
    public void unmappedNamespaceIsAConfigurationErrorNotAGuess() {
        AttachmentMetadata imp = meta().toBuilder().importId("7421").importType("BRSIMPORT").category(AttachmentStorageCategory.DATA_IMPORT).build();
        try {
            new AttachmentLocationResolver().resolve(imp, profile());
            Assert.fail("DATA_IMPORT namespace is blank");
        } catch (StorageException e) {
            Assert.assertEquals(e.status(), StorageValidationStatus.CONFIGURATION_ERROR);
        }
    }

    @Test
    public void unsupportedTemplateVariableIsRejected() {
        try {
            TemplatePathStrategy.render("{entryType}/{System.exit}", meta());
            Assert.fail();
        } catch (StorageException e) {
            Assert.assertEquals(e.status(), StorageValidationStatus.CONFIGURATION_ERROR);
        }
        try {
            TemplatePathStrategy.render("{entryType}/{evil}", meta());
            Assert.fail();
        } catch (StorageException e) {
            Assert.assertTrue(e.getMessage().contains("evil"));
        }
    }

    @Test
    public void pathDisagreeingWithTheStoredKeyIsReported() {
        StorageProfile p = new StorageProfile("dev", StorageProviderType.AZURE_BLOB, "CONNECTION_STRING", Map.of(),
                Map.of("DOCUMENT_FINAL", "docs"), Map.of("document", new StorageProfile.PathRule("DOCUMENT_FINAL", "{entryType}/{entryCode}/{fileName}")));
        AttachmentLocationResolver.Resolution r = new AttachmentLocationResolver().resolveChecked(meta(), p);
        Assert.assertFalse(r.pathMatchesStoredKey(), "the stored key has an epoch segment the template lacks");
        Assert.assertTrue(new AttachmentLocationResolver().resolveChecked(meta(), profile()).pathMatchesStoredKey());
    }

    @Test
    public void tenantFoldersInFrontOfTheStoredKeyAreAcceptedButADifferentTailIsNot() {
        StorageProfile tenant = new StorageProfile("dev", StorageProviderType.AZURE_BLOB, "CONNECTION_STRING", Map.of(),
                Map.of("DOCUMENT_FINAL", "docs"), Map.of("document", new StorageProfile.PathRule("DOCUMENT_FINAL", "{enterpriseId}/{instanceId}/{storedObjectKey}")));
        AttachmentMetadata withIds = meta().toBuilder().enterpriseId("ENT").instanceId("INS").build();
        AttachmentLocationResolver.Resolution ok = new AttachmentLocationResolver().resolveChecked(withIds, tenant);
        Assert.assertTrue(ok.pathMatchesStoredKey(), "{enterprise}/{instance}/<stored key> ends with the stored key");
        Assert.assertEquals(ok.location().objectKey(), "ENT/INS/" + meta().getStoredObjectKey());
        StorageProfile other = new StorageProfile("dev", StorageProviderType.AZURE_BLOB, "CONNECTION_STRING", Map.of(),
                Map.of("DOCUMENT_FINAL", "docs"), Map.of("document", new StorageProfile.PathRule("DOCUMENT_FINAL", "{enterpriseId}/{instanceId}/{entryType}/{fileName}")));
        Assert.assertFalse(new AttachmentLocationResolver().resolveChecked(withIds, other).pathMatchesStoredKey(), "a different tail is still a mismatch");
    }

    // ------------------------------------------------------------------ configuration

    @Test
    public void profilesAreParsedFromPrefixedKeysAndPlaceholdersResolve() {
        System.setProperty("STORAGE_TEST_CONTAINER", "docs-from-secret");
        try {
            Properties p = new Properties();
            p.setProperty("storage.profile.a.provider", "azure_blob");
            p.setProperty("storage.profile.a.account.name", "acct");
            p.setProperty("storage.profile.a.auth.mode", "CONNECTION_STRING");
            p.setProperty("storage.profile.a.namespace.DOCUMENT_FINAL", "${STORAGE_TEST_CONTAINER}");
            p.setProperty("storage.profile.a.namespace.DATA_IMPORT", "${STORAGE_NOT_SET_ANYWHERE}");
            p.setProperty("storage.profile.a.path.document.namespace", "DOCUMENT_FINAL");
            p.setProperty("storage.profile.a.path.document.template", "{storedObjectKey}");
            Map<String, StorageProfile> profiles = StorageConfigLoader.parse(p);
            StorageProfile a = profiles.get("a");
            Assert.assertEquals(a.provider(), StorageProviderType.AZURE_BLOB);
            Assert.assertEquals(a.namespaceFor("DOCUMENT_FINAL"), "docs-from-secret");
            Assert.assertEquals(a.pathRule("document").template(), "{storedObjectKey}");
            try {
                a.namespaceFor("DATA_IMPORT");
                Assert.fail("unresolved placeholder must not become a namespace");
            } catch (StorageException e) {
                Assert.assertEquals(e.status(), StorageValidationStatus.CONFIGURATION_ERROR);
            }
        } finally {
            System.clearProperty("STORAGE_TEST_CONTAINER");
        }
    }

    @Test
    public void unknownOrMissingProviderFailsFast() {
        Properties p = new Properties();
        p.setProperty("storage.profile.x.provider", "GOOGLE_CLOUD");
        try {
            StorageConfigLoader.parse(p);
            Assert.fail();
        } catch (StorageException e) {
            Assert.assertTrue(e.getMessage().contains("unknown provider"));
        }
        Properties q = new Properties();
        q.setProperty("storage.profile.y.account.name", "acct");
        try {
            StorageConfigLoader.parse(q);
            Assert.fail();
        } catch (StorageException e) {
            Assert.assertTrue(e.getMessage().contains("no provider"));
        }
    }

    @Test
    public void everyBlueprintSettingMapsToAnOwnerKeyOrAProfileKeyWithADefault() throws Exception {
        // blueprint YAML setting -> properties key; scalar ones must be Owner methods, keyed ones must appear in config/storage.properties
        String[] scalar = {"storage.enabled", "storage.profile", "storage.validation.mode", "storage.validation.timeout.seconds",
                "storage.validation.retry.count", "storage.validation.retry.interval.millis", "storage.validation.verify.source.checksum",
                "storage.validation.verify.file.format", "storage.allow.provider.override", "storage.provider"};
        java.util.Set<String> ownerKeys = new java.util.HashSet<>();
        for (Method m : StorageConfig.class.getDeclaredMethods()) {
            org.aeonbits.owner.Config.Key k = m.getAnnotation(org.aeonbits.owner.Config.Key.class);
            if (k != null) ownerKeys.add(k.value());
        }
        for (String key : scalar) Assert.assertTrue(ownerKeys.contains(key), "no Owner method for " + key);

        Properties props = new Properties();
        try (InputStream in = java.nio.file.Files.newInputStream(Path.of("src", "test", "resources", "config", "storage.properties"))) {
            props.load(in);
        }
        String[] keyed = {"storage.profile.dev.provider", "storage.profile.dev.account.name", "storage.profile.dev.endpoint",
                "storage.profile.dev.hns.enabled", "storage.profile.dev.region", "storage.profile.dev.auth.mode",
                "storage.profile.dev.namespace.DOCUMENT_FINAL", "storage.profile.dev.namespace.DOCUMENT_TEMP",
                "storage.profile.dev.namespace.DATA_IMPORT", "storage.profile.dev.path.document.namespace",
                "storage.profile.dev.path.document.template", "storage.profile.dev.path.temporary-document.namespace",
                "storage.profile.dev.path.temporary-document.template", "storage.profile.dev.path.data-import.namespace",
                "storage.profile.dev.path.data-import.template"};
        for (String key : keyed) Assert.assertTrue(props.containsKey(key), "config/storage.properties lacks " + key);
        Assert.assertEquals(StorageConfigLoader.parse(props).get("dev").provider(), StorageProviderType.AZURE_BLOB);
        // and no secret is stored in the file
        for (String name : props.stringPropertyNames()) {
            Assert.assertFalse(name.toLowerCase().contains("key") && !props.getProperty(name).isBlank() && !name.contains("namespace"),
                    "a secret-looking key has a value: " + name);
            Assert.assertFalse(props.getProperty(name).contains("AccountKey="), "connection string in config: " + name);
        }
    }

    // ------------------------------------------------------------------ registry and client manager

    @Test
    public void aProfileWhoseProviderIsNotPackagedFailsFast() {
        StorageProfile aws = new StorageProfile("aws", StorageProviderType.AWS_S3, "DEFAULT_CREDENTIAL_CHAIN", Map.of(), Map.of(), Map.of());
        StorageProviderRegistry registry = new StorageProviderRegistry(List.of());
        try {
            registry.create(aws);
            Assert.fail();
        } catch (StorageException e) {
            Assert.assertEquals(e.status(), StorageValidationStatus.PROVIDER_NOT_REGISTERED);
        }
        Assert.assertFalse(registry.supports(StorageProviderType.AWS_S3));
    }

    @Test(expectedExceptions = IllegalArgumentException.class)
    public void twoFactoriesForOneProviderAreRejected() {
        InMemoryStorageProvider m = new InMemoryStorageProvider();
        new StorageProviderRegistry(List.of(new InMemoryStorageProviderFactory(StorageProviderType.AZURE_BLOB, m),
                new InMemoryStorageProviderFactory(StorageProviderType.AZURE_BLOB, m)));
    }

    @Test
    public void unknownProfileIsReportedAndProvidersAreCachedAndClosed() {
        InMemoryStorageProvider mem = new InMemoryStorageProvider();
        StorageClientManager clients = manager(mem);
        try {
            clients.getProvider("nope");
            Assert.fail();
        } catch (StorageException e) {
            Assert.assertEquals(e.status(), StorageValidationStatus.PROFILE_NOT_FOUND);
        }
        ObjectStorageProvider first = clients.getProvider("dev");
        Assert.assertSame(clients.getProvider("dev"), first, "one client per profile");
        clients.close();
        Assert.assertTrue(mem.isClosed());
    }

    @Test
    public void theProviderInterfaceHasNoWriteOperation() {
        for (Method m : ObjectStorageProvider.class.getMethods()) {
            String n = m.getName().toLowerCase();
            for (String bad : new String[]{"put", "upload", "delete", "remove", "write", "copy", "move", "overwrite", "create", "set"}) {
                Assert.assertFalse(n.startsWith(bad), "read-only module: found " + m.getName());
            }
        }
    }

    // ------------------------------------------------------------------ integrity

    @Test
    public void fullIntegrityPassesWhenSizeAndSha256Match() {
        InMemoryStorageProvider mem = withObject(BYTES);
        StorageValidationResult r = run(mem, fingerprint(), StorageValidationMode.FULL_INTEGRITY);
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.PASSED, r.getSafeErrorMessage());
        Assert.assertTrue(r.isChecksumVerified() && r.isChecksumMatches() && r.isDownloadSuccessful());
        Assert.assertEquals(r.getDownloadedSize(), Long.valueOf(BYTES.length));
        Assert.assertEquals(mem.streamCalls(), 1, "one read gives byte count and digest");
        Assert.assertEquals(r.getProviderName(), "IN_MEMORY");
    }

    @Test
    public void existsOnlyAndMetadataModesDoNotDownload() {
        InMemoryStorageProvider mem = withObject(BYTES);
        Assert.assertEquals(run(mem, fingerprint(), StorageValidationMode.EXISTS_ONLY).getStatus(), StorageValidationStatus.PASSED);
        Assert.assertEquals(run(mem, fingerprint(), StorageValidationMode.METADATA).getStatus(), StorageValidationStatus.PASSED);
        Assert.assertEquals(mem.streamCalls(), 0);
    }

    @Test
    public void aWrongSizeIsASizeMismatchBeforeAnyDownload() {
        InMemoryStorageProvider mem = withObject("short".getBytes());
        StorageValidationResult r = run(mem, fingerprint(), StorageValidationMode.FULL_INTEGRITY);
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.SIZE_MISMATCH);
        Assert.assertEquals(mem.streamCalls(), 0);
    }

    @Test
    public void sameSizeDifferentBytesIsAChecksumMismatch() {
        byte[] other = BYTES.clone();
        other[0] ^= 1;
        StorageValidationResult r = run(withObject(other), fingerprint(), StorageValidationMode.FULL_INTEGRITY);
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.CHECKSUM_MISMATCH);
        Assert.assertTrue(r.isChecksumVerified());
        Assert.assertFalse(r.isChecksumMatches());
    }

    @Test
    public void withoutAnIndependentHashTheResultIsNotVerifiableNeverAPass() {
        UploadArtifactFingerprint noHash = new UploadArtifactFingerprint("f.xlsx", BYTES.length, null, "xlsx");
        StorageValidationResult r = run(withObject(BYTES), noHash, StorageValidationMode.FULL_INTEGRITY);
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.INTEGRITY_NOT_VERIFIABLE);
        Assert.assertEquals(r.getStatus().kind(), StorageValidationStatus.Kind.SKIP);
        Assert.assertFalse(r.isChecksumVerified());
    }

    @Test
    public void aTruncatedDownloadIsIncompleteNotACorruptChecksum() {
        InMemoryStorageProvider mem = withObject(BYTES).truncateAfter(loc(), 10);
        StorageValidationResult r = run(mem, fingerprint(), StorageValidationMode.FULL_INTEGRITY);
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.DOWNLOAD_INCOMPLETE);
        Assert.assertEquals(r.getDownloadedSize(), Long.valueOf(10));
        Assert.assertNull(r.getActualSha256(), "a partial read never yields a hash");
    }

    @Test
    public void missingObjectMissingNamespaceAndDeniedAccessStayDistinct() {
        InMemoryStorageProvider mem = new InMemoryStorageProvider().addNamespace("docs");
        Assert.assertEquals(run(mem, fingerprint(), StorageValidationMode.METADATA).getStatus(), StorageValidationStatus.OBJECT_NOT_FOUND);

        InMemoryStorageProvider noNs = new InMemoryStorageProvider();
        Assert.assertEquals(run(noNs, fingerprint(), StorageValidationMode.METADATA).getStatus(),
                StorageValidationStatus.CONTAINER_OR_BUCKET_NOT_FOUND);

        InMemoryStorageProvider denied = withObject(BYTES).deny(loc());
        StorageValidationResult r = run(denied, fingerprint(), StorageValidationMode.METADATA);
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.AUTHORIZATION_FAILED);
        Assert.assertNotEquals(r.getStatus(), StorageValidationStatus.OBJECT_NOT_FOUND, "403 is never 'missing'");
        Assert.assertEquals(r.getStatus().kind(), StorageValidationStatus.Kind.ERROR);
    }

    @Test
    public void onlyTransientFailuresAreRetried() {
        InMemoryStorageProvider flaky = withObject(BYTES).failTransiently(loc(), 1);
        StorageValidationResult ok = run(flaky, fingerprint(), StorageValidationMode.FULL_INTEGRITY);
        Assert.assertEquals(ok.getStatus(), StorageValidationStatus.PASSED);
        Assert.assertEquals(ok.getAttempts(), 2);

        InMemoryStorageProvider down = withObject(BYTES).failTransiently(loc(), 100);
        StorageValidationResult bad = run(down, fingerprint(), StorageValidationMode.FULL_INTEGRITY);
        Assert.assertEquals(bad.getStatus(), StorageValidationStatus.CONNECTION_FAILED);
        Assert.assertEquals(bad.getAttempts(), 3, "retry count 2 = three attempts, bounded");

        InMemoryStorageProvider denied = withObject(BYTES).deny(loc());
        Assert.assertEquals(run(denied, fingerprint(), StorageValidationMode.METADATA).getAttempts(), 1, "authorization is never retried");
    }

    @Test
    public void formatValidationRunsOnlyInThatMode() {
        FileFormatValidator rejecting = new FileFormatValidator() {
            @Override public boolean supports(String fileName) { return fileName.endsWith(".xlsx"); }
            @Override public String validate(InputStream input, String fileName) { return "not a workbook"; }
        };
        ObjectStorageValidationService svc = new ObjectStorageValidationService(manager(withObject(BYTES)), List.of(rejecting));
        Assert.assertEquals(svc.validate("1", loc(), fingerprint(), settings(StorageValidationMode.FULL_INTEGRITY)).getStatus(),
                StorageValidationStatus.PASSED);
        StorageValidationResult r = svc.validate("1", loc(), fingerprint(), settings(StorageValidationMode.FORMAT_VALIDATION));
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.FORMAT_VALIDATION_FAILED);
        Assert.assertTrue(r.isFormatChecked());
    }

    @Test
    public void unknownProfileInTheServiceIsProfileNotFound() {
        StorageObjectLocation l = new StorageObjectLocation("ghost", "docs", "a/b");
        StorageValidationResult r = new ObjectStorageValidationService(manager(new InMemoryStorageProvider()))
                .validate("1", l, fingerprint(), settings(StorageValidationMode.METADATA));
        Assert.assertEquals(r.getStatus(), StorageValidationStatus.PROFILE_NOT_FOUND);
    }

    // ------------------------------------------------------------------ redaction and reporting

    @Test
    public void secretsNeverSurviveRedaction() {
        String cs = "DefaultEndpointsProtocol=https;AccountName=acct;AccountKey=abcdEFGH1234+/==;EndpointSuffix=core.windows.net";
        String out = SecretRedactor.redact("failed with " + cs);
        Assert.assertFalse(out.contains("abcdEFGH1234"), out);
        Assert.assertFalse(out.contains("core.windows.net"), out);
        String sas = SecretRedactor.redact("GET https://acct.blob.core.windows.net/c/b?sv=2024-01-01&sig=SECRETSIG%2Bx&se=2026-12-01T00:00:00Z");
        Assert.assertFalse(sas.contains("SECRETSIG"), sas);
        Assert.assertTrue(sas.contains("https://acct.blob.core.windows.net/c/b"), "the non-secret part stays readable: " + sas);
        Assert.assertFalse(SecretRedactor.redact("Authorization: Bearer eyJhbGciOi.abc.def").contains("eyJhbGciOi"));
        Assert.assertFalse(SecretRedactor.redact("key AKIAABCDEFGHIJKLMNOP used").contains("AKIAABCDEFGHIJKLMNOP"));
        Assert.assertEquals(SecretRedactor.redact("plain text without secrets"), "plain text without secrets");
    }

    @Test
    public void theReportTableCarriesNoSecretAndShowsTheComparison() {
        StorageValidationResult r = run(withObject(BYTES), fingerprint(), StorageValidationMode.FULL_INTEGRITY);
        StringBuilder all = new StringBuilder();
        for (String[] row : AttachmentStorageReportLogger.rows(r)) all.append(String.join(" | ", row)).append('\n');
        Assert.assertTrue(all.toString().contains("MATCHED"), all.toString());
        Assert.assertTrue(all.toString().contains("PASSED"));
        Assert.assertFalse(all.toString().toLowerCase().contains("accountkey"));
    }

    // ------------------------------------------------------------------ ERP bridge

    @Test
    public void theAdmAttachedFilesRowMapsToItsStoredKeySegments() {
        AdmAttachedFile row = new AdmAttachedFile();
        row.setCode(120);
        row.setEntryType("VMP");
        row.setEntryCode("1190290");
        row.setFilename("VMP/1190290/1795779718/AP_ATTACH_ace43bab.xlsx");
        row.setFiletype(".xlsx");
        row.setFilesize(3547);
        AttachmentMetadata m = AdmAttachedFilesMetadataRepository.map(row);
        Assert.assertEquals(m.getStoredObjectKey(), "VMP/1190290/1795779718/AP_ATTACH_ace43bab.xlsx");
        Assert.assertEquals(m.getFileName(), "AP_ATTACH_ace43bab.xlsx");
        Assert.assertEquals(m.getTimestamp(), "1795779718");
        Assert.assertEquals(m.getFileSize(), Long.valueOf(3547));
        Assert.assertNull(m.getEnterpriseId(), "the DB row carries no enterprise id");
    }

    /** Plain class (not a java.lang.reflect.Proxy): the logging aspect weaves test lambdas and calls toString() on parameters, which re-enters a proxy handler. */
    private static final class FakeStorageConfig implements StorageConfig {
        @Override public String tenantEnterpriseId() { return ""; }
        @Override public String tenantInstanceId() { return ""; }
        @Override public int apiConnectedSite() { return 1; }
        @Override public int apiConnectedOu() { return 1; }
        @Override public String locationSource() { return "AUTO"; }

        private final boolean enabled;

        FakeStorageConfig(boolean enabled) {
            this.enabled = enabled;
        }

        @Override public String enabled() { return enabled ? "yes" : "no"; }
        @Override public String activeProfile() { return "dev"; }
        @Override public String validationMode() { return "FULL_INTEGRITY"; }
        @Override public int timeoutSeconds() { return 5; }
        @Override public int retryCount() { return 1; }
        @Override public long retryIntervalMillis() { return 1L; }
        @Override public boolean verifySourceChecksum() { return true; }
        @Override public boolean verifyFileFormat() { return false; }
        @Override public boolean allowProviderOverride() { return false; }
        @Override public String providerOverride() { return ""; }
    }

    private static StorageConfig config(boolean enabled) {
        return new FakeStorageConfig(enabled);
    }

    private static GeneratedFile generated(byte[] bytes) {
        return GeneratedFile.builder().path(Path.of("target", "x.xlsx")).fileName("AP_ATTACH_ace43bab.xlsx").format(FileFormat.XLSX)
                .sizeInBytes(bytes.length).sha256(FileHashUtils.sha256(bytes)).build();
    }

    private static ObjectStorageVerifier verifier(boolean enabled, InMemoryStorageProvider mem, List<AttachmentMetadata> rows) {
        StorageRuntime rt = StorageRuntime.of(Map.of("dev", profile()),
                List.of(new InMemoryStorageProviderFactory(StorageProviderType.AZURE_BLOB, mem)));
        return new ObjectStorageVerifier(() -> config(enabled), () -> rt, entryCode -> rows);
    }

    private static AttachmentReference ref(String entryCode) {
        return AttachmentReference.builder().documentType("AP_VOUCHER").entryCode(entryCode).entryType("VMP")
                .fileName("AP_ATTACH_ace43bab.xlsx").build();
    }

    @Test
    public void theVerifierPassesFailsErrorsAndSkipsWithoutFalsePasses() {
        GeneratedFile file = generated(BYTES);

        AttachmentCheckResult pass = verifier(true, withObject(BYTES), List.of(meta())).verify(ref("1190290"), file);
        Assert.assertEquals(pass.getStatus(), AttachmentCheckResult.Status.PASS, pass.getDetail());

        byte[] tampered = BYTES.clone();
        tampered[3] ^= 7;
        AttachmentCheckResult fail = verifier(true, withObject(tampered), List.of(meta())).verify(ref("1190290"), file);
        Assert.assertEquals(fail.getStatus(), AttachmentCheckResult.Status.FAIL);
        Assert.assertTrue(fail.getDetail().contains("CHECKSUM_MISMATCH"));

        AttachmentCheckResult denied = verifier(true, withObject(BYTES).deny(loc()), List.of(meta())).verify(ref("1190290"), file);
        Assert.assertEquals(denied.getStatus(), AttachmentCheckResult.Status.ERROR, "authorization is an infrastructure error, not a missing file");

        AttachmentCheckResult noRow = verifier(true, withObject(BYTES), List.of()).verify(ref("1190290"), file);
        Assert.assertEquals(noRow.getStatus(), AttachmentCheckResult.Status.FAIL);

        Assert.assertEquals(verifier(false, withObject(BYTES), List.of(meta())).verify(ref("1190290"), file).getStatus(),
                AttachmentCheckResult.Status.SKIP);
        Assert.assertEquals(verifier(true, withObject(BYTES), List.of(meta())).verify(ref(null), file).getStatus(),
                AttachmentCheckResult.Status.SKIP);
    }
}
