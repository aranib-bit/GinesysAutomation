package com.gsl.file.generator;

import com.gsl.file.model.FileFormat;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.io.FileComparator;
import com.gsl.utils.io.FileHashUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Files of a precisely chosen size or shape for upload-limit and file-type scenarios: exact byte count, zero bytes, content that does not
 * match its extension, a name with an unsupported extension. Deterministic by seed. Not rendered documents: the body is seeded filler after
 * the extension's leading signature bytes, so a size or type check sees a believable file of exactly N bytes.
 */
public final class BoundaryFiles {

    private BoundaryFiles() {}

    /** A file {@code size} bytes long named {@code fileName}; starts with the signature of the name's extension when one is known. */
    public static GeneratedFile exactSize(Path dir, String fileName, long size, long seed) {
        if (size < 0) throw new IllegalArgumentException("size must be >= 0");
        byte[] sig = FileComparator.signatureFor(extensionOf(fileName));
        return write(dir, fileName, size, sig == null ? new byte[0] : sig, seed);
    }

    public static GeneratedFile zeroByte(Path dir, String fileName) {
        return write(dir, fileName, 0, new byte[0], 0);
    }

    /** Bytes that start like {@code contentOf} (e.g. a PNG) saved under {@code fileName} (e.g. ".pdf"): extension and content disagree. */
    public static GeneratedFile mismatched(Path dir, String fileName, FileFormat contentOf, long size, long seed) {
        byte[] sig = FileComparator.signatureFor(contentOf.getExtension());
        return write(dir, fileName, size, sig == null ? new byte[0] : sig, seed);
    }

    private static GeneratedFile write(Path dir, String fileName, long size, byte[] prefix, long seed) {
        try {
            Files.createDirectories(dir);
            Path path = dir.resolve(fileName);
            Random rnd = new Random(seed);
            try (var out = Files.newOutputStream(path)) {
                long written = 0;
                int head = (int) Math.min(prefix.length, size);
                out.write(prefix, 0, head);
                written += head;
                byte[] buf = new byte[8192];
                while (written < size) {
                    rnd.nextBytes(buf);
                    int n = (int) Math.min(buf.length, size - written);
                    out.write(buf, 0, n);
                    written += n;
                }
            }
            return GeneratedFile.builder().path(path).fileName(fileName).format(formatOf(fileName)).sizeInBytes(Files.size(path))
                    .sha256(FileHashUtils.sha256(path)).contentProfile("BOUNDARY").randomSeed(seed).build();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write boundary file " + fileName, e);
        }
    }

    private static String extensionOf(String fileName) {
        int i = fileName.lastIndexOf('.');
        return i < 0 ? "" : fileName.substring(i + 1);
    }

    /** The matching {@link FileFormat}, or null for an extension the framework has no format for (e.g. exe). */
    private static FileFormat formatOf(String fileName) {
        String ext = extensionOf(fileName).toLowerCase();
        for (FileFormat f : FileFormat.values()) {
            if (f.getExtension().equals(ext)) return f;
        }
        return null;
    }
}
