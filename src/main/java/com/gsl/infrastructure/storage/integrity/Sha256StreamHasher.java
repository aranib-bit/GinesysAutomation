package com.gsl.infrastructure.storage.integrity;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** One pass over a plain {@link InputStream}: byte count and SHA-256 together, fixed 64 KiB buffer, never the whole object in memory. */
public final class Sha256StreamHasher {

    /** Bytes actually read and their SHA-256 (lower-case hex). */
    public record Observation(long bytes, String sha256) {}

    private static final int BUFFER = 64 * 1024;

    private Sha256StreamHasher() {}

    /** A stream failure partway through surfaces as {@link PartialReadException} carrying the bytes seen so far (a partial read never yields a hash). */
    public static Observation hash(InputStream input) throws PartialReadException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every Java platform", e);
        }
        byte[] buffer = new byte[BUFFER];
        long count = 0;
        try (InputStream in = input) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
                count += read;
            }
        } catch (IOException | RuntimeException e) {
            throw new PartialReadException(count, e);
        }
        return new Observation(count, HexFormat.of().formatHex(digest.digest()));
    }

    /** The stream broke after {@code bytesRead} bytes. */
    public static final class PartialReadException extends Exception {
        private final long bytesRead;

        PartialReadException(long bytesRead, Throwable cause) {
            super("stream interrupted after " + bytesRead + " bytes", cause);
            this.bytesRead = bytesRead;
        }

        public long bytesRead() {
            return bytesRead;
        }
    }
}
