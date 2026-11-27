package com.gsl.utils.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generic byte-level comparison of two files (size, SHA-256, first differing offset) and a leading-bytes ("magic") format check.
 * Knows nothing about attachments. Bytes are compared, never base64 text (base64 is only an encoding of the same bytes).
 */
public final class FileComparator {

    private FileComparator() {}

    /** Outcome of {@link #compare}; {@code firstMismatchOffset} is -1 when the files are identical. */
    public record Result(long expectedSize, long actualSize, String expectedSha256, String actualSha256, long firstMismatchOffset) {
        public boolean identical() {
            return firstMismatchOffset == -1 && expectedSize == actualSize && expectedSha256.equals(actualSha256);
        }

        public String describe() {
            if (identical()) return "identical (" + actualSize + " bytes, sha256=" + actualSha256 + ")";
            return "expected " + expectedSize + " bytes (sha256=" + expectedSha256 + ") but got " + actualSize + " bytes (sha256="
                    + actualSha256 + "); first differing byte at offset " + firstMismatchOffset;
        }
    }

    public static Result compare(Path expected, Path actual) {
        try {
            long mismatch = Files.mismatch(expected, actual);
            return new Result(Files.size(expected), Files.size(actual), FileHashUtils.sha256(expected), FileHashUtils.sha256(actual), mismatch);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to compare " + expected.getFileName() + " with " + actual.getFileName(), e);
        }
    }

    /** The leading bytes a file of this extension must start with; null when the extension has no known signature. */
    public static byte[] signatureFor(String extension) {
        if (extension == null) return null;
        return switch (extension.toLowerCase().replace(".", "")) {
            case "pdf" -> new byte[]{'%', 'P', 'D', 'F', '-'};
            case "png" -> new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
            case "jpg", "jpeg" -> new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
            case "docx", "xlsx", "zip" -> new byte[]{'P', 'K', 0x03, 0x04};
            default -> null;
        };
    }

    /** True when the file starts with the signature of its extension, or the extension has no known signature (nothing to check). */
    public static boolean hasExpectedSignature(Path file, String extension) {
        byte[] sig = signatureFor(extension);
        if (sig == null) return true;
        try (var in = Files.newInputStream(file)) {
            byte[] head = in.readNBytes(sig.length);
            return java.util.Arrays.equals(head, sig);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read " + file.getFileName(), e);
        }
    }
}
