package com.tests.attachment;

import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.model.AttachmentStorageMode;
import com.gsl.attachment.storage.AttachmentStorageResolver;
import com.gsl.attachment.storage.DbAttachmentVerifier;
import com.gsl.attachment.validation.AttachmentCheck;
import com.gsl.attachment.validation.AttachmentCheckResult;
import com.gsl.attachment.validation.AttachmentValidationPlan;
import com.gsl.database.dao.adm.AdmAttachedFilesDao;
import com.gsl.file.factory.FileArtifactFactory;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.model.adm.AdmAttachedFile;
import com.gsl.utils.io.FileHashUtils;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;

/** Pure unit tests (no browser, no DB). Run with -Denv=clone-staging. */
public class AttachmentFrameworkUnitTest {

    private final FileArtifactFactory factory = new FileArtifactFactory();

    private GeneratedFile txt(String profile, int lines, long seed) {
        return factory.generate(FileSpec.builder().format(FileFormat.TXT).fileNamePrefix("AP_ATT")
                .contentProfile(profile).recordCount(lines).randomSeed(seed).build());
    }

    @Test
    public void txtHashAndSizeMatchFile() throws Exception {
        GeneratedFile f = txt("MULTI_LINE_TEXT", 5, 7);
        assertEquals(f.getSizeInBytes(), Files.size(f.getPath()));
        assertEquals(f.getSha256(), FileHashUtils.sha256(Files.readAllBytes(f.getPath())));
        assertTrue(f.getFileName().endsWith(".txt"));
        FileArtifactFactory.cleanup(f);
        assertFalse(Files.exists(f.getPath()));
    }

    @Test
    public void sameSeedAndExecutionIsDeterministic() throws Exception {
        Path dir = Path.of("target", "test-artifacts", "unit-determinism");
        FileGenerationContext ctx = FileGenerationContext.builder().executionId("EXEC1").outputDirectory(dir).build();
        FileSpec spec = FileSpec.builder().format(FileFormat.TXT).fileNamePrefix("X").contentProfile("UNICODE_TEXT")
                .recordCount(3).randomSeed(42).build();
        String h1 = factory.generate(spec, ctx).getSha256();
        String h2 = factory.generate(spec, ctx).getSha256();
        assertEquals(h1, h2);
        String h3 = factory.generate(spec.toBuilder().randomSeed(43).build(), ctx).getSha256();
        assertNotEquals(h1, h3);
    }

    @Test
    public void parallelInvocationsGetDistinctFiles() {
        assertNotEquals(txt("BASIC_TEXT", 1, 1).getPath(), txt("BASIC_TEXT", 1, 1).getPath());
    }

    @Test
    public void fileNameIsSanitized() {
        GeneratedFile f = factory.generate(FileSpec.builder().format(FileFormat.TXT)
                .fileNamePrefix("../..\\evil name").randomSeed(1).build());
        assertFalse(f.getFileName().contains("/") || f.getFileName().contains("\\") || f.getFileName().contains(".."));
    }

    @Test(expectedExceptions = IllegalArgumentException.class)
    public void unsupportedFormatIsRejected() {
        factory.generate(FileSpec.builder().format(FileFormat.CSV).fileNamePrefix("x").build());   // CSV has no generator yet (TXT and XLSX do)
    }

    @Test
    public void validationProfiles() {
        assertTrue(AttachmentValidationPlan.FULL_BACKEND.includes(AttachmentCheck.STORAGE));
        assertFalse(AttachmentValidationPlan.PERSISTENCE.includes(AttachmentCheck.STORAGE));
        assertEquals(AttachmentValidationPlan.fromProfile(null), AttachmentValidationPlan.FULL_BACKEND);
        assertEquals(AttachmentValidationPlan.fromProfile("basic_upload"), AttachmentValidationPlan.BASIC_UPLOAD);
    }

    @Test
    public void unregisteredStorageModeSkipsNotPasses() {
        AttachmentStorageResolver resolver = new AttachmentStorageResolver(AttachmentStorageMode.AZURE_BLOB);
        AttachmentCheckResult r = resolver.verify(AttachmentReference.builder().build(), txt("BASIC_TEXT", 1, 1));
        assertEquals(r.getStatus(), AttachmentCheckResult.Status.SKIP);
    }

    private static AdmAttachedFile row(String name, long size, long inlineBytes) {
        AdmAttachedFile r = new AdmAttachedFile();
        r.setCode(1);
        r.setEntryType("VCH");
        r.setEntryCode("100");
        r.setFilename(name);
        r.setFiletype(".txt");
        r.setFilesize(size);
        r.setFilestorageBytes(inlineBytes);
        return r;
    }

    @Test
    public void dbVerifierEvaluatesRows() {
        GeneratedFile f = txt("BASIC_TEXT", 1, 9);
        DbAttachmentVerifier v = new DbAttachmentVerifier(() -> null);
        AttachmentReference ref = AttachmentReference.builder().entryCode("100").fileName(f.getFileName()).build();
        String stored = "VCH/100/1793844129/" + f.getFileName();

        assertEquals(DbVerifierProbe.eval(v, ref, f, List.of(row(stored, f.getSizeInBytes(), 0))).getStatus(),
                AttachmentCheckResult.Status.PASS);
        assertEquals(DbVerifierProbe.eval(v, ref, f, List.of(row(stored, f.getSizeInBytes() + 1, 0))).getStatus(),
                AttachmentCheckResult.Status.FAIL);
        assertEquals(DbVerifierProbe.eval(v, ref, f, List.of(row("VCH/100/1/other.txt", f.getSizeInBytes(), 0)))
                .getStatus(), AttachmentCheckResult.Status.FAIL);
        assertEquals(DbVerifierProbe.eval(v, ref, f, List.of()).getStatus(), AttachmentCheckResult.Status.FAIL);

        AttachmentReference wrongType = AttachmentReference.builder().entryCode("100").entryType("GRC")
                .fileName(f.getFileName()).build();
        assertEquals(DbVerifierProbe.eval(v, wrongType, f, List.of(row(stored, f.getSizeInBytes(), 0))).getStatus(),
                AttachmentCheckResult.Status.FAIL);
    }

    private static final class DbVerifierProbe {
        static AttachmentCheckResult eval(DbAttachmentVerifier v, AttachmentReference ref, GeneratedFile f,
                                          List<AdmAttachedFile> rows) {
            return v.evaluate(ref, f, rows, (AdmAttachedFilesDao) null);
        }
    }
}
