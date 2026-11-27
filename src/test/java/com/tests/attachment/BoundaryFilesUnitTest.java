package com.tests.attachment;

import com.gsl.file.generator.BoundaryFiles;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.io.FileComparator;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.testng.Assert.*;

/** Boundary-file factory and byte comparison: pure file I/O, no browser, DB or secrets. Run with -Denv=clone-staging. */
public class BoundaryFilesUnitTest {

    private static Path dir() throws Exception {
        return Files.createTempDirectory(Path.of("target"), "boundary-");
    }

    @Test
    public void exactSizeFilesHaveExactlyThatManyBytesAndTheExtensionsSignature() throws Exception {
        for (long size : new long[]{1, 3, 5, 8, 1024, 8193, 100_000}) {
            GeneratedFile f = BoundaryFiles.exactSize(dir(), "a.pdf", size, 7);
            assertEquals(Files.size(f.getPath()), size, "exact size " + size);
            assertEquals(f.getSizeInBytes(), size);
            assertEquals(f.getFormat(), FileFormat.PDF);
        }
        GeneratedFile pdf = BoundaryFiles.exactSize(dir(), "a.pdf", 5000, 7);
        assertTrue(FileComparator.hasExpectedSignature(pdf.getPath(), "pdf"));
        assertTrue(FileComparator.hasExpectedSignature(BoundaryFiles.exactSize(dir(), "b.png", 5000, 7).getPath(), "png"));
        assertTrue(FileComparator.hasExpectedSignature(BoundaryFiles.exactSize(dir(), "c.docx", 5000, 7).getPath(), "docx"));
    }

    @Test
    public void sameSeedSameBytesDifferentSeedDifferentBytes() throws Exception {
        GeneratedFile a = BoundaryFiles.exactSize(dir(), "x.jpg", 4000, 1);
        GeneratedFile b = BoundaryFiles.exactSize(dir(), "x.jpg", 4000, 1);
        GeneratedFile c = BoundaryFiles.exactSize(dir(), "x.jpg", 4000, 2);
        assertEquals(a.getSha256(), b.getSha256());
        assertNotEquals(a.getSha256(), c.getSha256());
    }

    @Test
    public void zeroByteAndUnsupportedExtensionFiles() throws Exception {
        GeneratedFile z = BoundaryFiles.zeroByte(dir(), "empty.pdf");
        assertEquals(Files.size(z.getPath()), 0);
        GeneratedFile exe = BoundaryFiles.exactSize(dir(), "run.exe", 2048, 3);
        assertNull(exe.getFormat(), "exe has no FileFormat");
        assertEquals(Files.size(exe.getPath()), 2048);
    }

    @Test
    public void mismatchedContentDoesNotMatchItsExtension() throws Exception {
        GeneratedFile f = BoundaryFiles.mismatched(dir(), "fake.pdf", FileFormat.PNG, 3000, 5);
        assertFalse(FileComparator.hasExpectedSignature(f.getPath(), "pdf"), "a PNG named .pdf");
        assertTrue(FileComparator.hasExpectedSignature(f.getPath(), "png"));
    }

    @Test
    public void comparisonReportsTheFirstDifferingByte() throws Exception {
        GeneratedFile a = BoundaryFiles.exactSize(dir(), "same.xlsx", 3000, 9);
        GeneratedFile copy = BoundaryFiles.exactSize(dir(), "same.xlsx", 3000, 9);
        assertTrue(FileComparator.compare(a.getPath(), copy.getPath()).identical());

        byte[] bytes = Files.readAllBytes(copy.getPath());
        bytes[1234] ^= 0x01;
        Files.write(copy.getPath(), bytes);
        FileComparator.Result r = FileComparator.compare(a.getPath(), copy.getPath());
        assertFalse(r.identical());
        assertEquals(r.firstMismatchOffset(), 1234);
        assertTrue(r.describe().contains("offset 1234"));

        Files.write(copy.getPath(), java.util.Arrays.copyOf(Files.readAllBytes(a.getPath()), 2999));
        FileComparator.Result shorter = FileComparator.compare(a.getPath(), copy.getPath());
        assertFalse(shorter.identical(), "a truncated copy is not identical");
        assertEquals(shorter.firstMismatchOffset(), 2999);
    }

    @Test
    public void contentMatcherPairsStoredRowsWithUploadsOneToOne() {
        var ok = com.gsl.utils.io.ContentMatcher.match(java.util.List.of("b", "a"), java.util.List.of("a", "b"));
        assertTrue(ok.ok(), ok.detail());
        // the first upload was overwritten by the second: both stored rows hold the second upload's bytes
        var overwritten = com.gsl.utils.io.ContentMatcher.match(java.util.List.of("b", "b"), java.util.List.of("a", "b"));
        assertFalse(overwritten.ok());
        assertTrue(overwritten.detail().contains("duplicates upload #1"), overwritten.detail());
        assertTrue(overwritten.detail().contains("upload #0 was not found in storage"), overwritten.detail());
        var foreign = com.gsl.utils.io.ContentMatcher.match(java.util.List.of("x"), java.util.List.of("a"));
        assertFalse(foreign.ok());
        assertTrue(foreign.detail().contains("holds NO uploaded content"));
        assertFalse(com.gsl.utils.io.ContentMatcher.match(java.util.List.of(), java.util.List.of("a")).ok(), "an upload that was not stored");
    }

    @Test
    public void downloadFileInputIsTheCapturedShape() {
        assertEquals(com.gsl.infrastructure.storage.attachment.AttachmentDownloadApi.buildInput("VMP/1190831/1795806810/a b.xlsx", 183, 1795806978L),
                "{\"fileName\":\"VMP/1190831/1795806810/a b.xlsx\",\"code\":183,\"timestamp\":1795806978}");
        assertTrue(com.gsl.infrastructure.storage.attachment.AttachmentDownloadApi.buildInput("a\"b\\c", 1, 2).contains("a\\\"b\\\\c"));
    }
}
