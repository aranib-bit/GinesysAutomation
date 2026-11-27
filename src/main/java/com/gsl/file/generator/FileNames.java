package com.gsl.file.generator;

/** Filename sanitizing shared by generators (prevents path traversal and illegal characters). */
final class FileNames {

    private FileNames() {}

    static String build(String prefix, String executionId, String extension) {
        String base = sanitize(prefix == null || prefix.isBlank() ? "ATTACHMENT" : prefix);
        String exec = sanitize(executionId == null ? "" : executionId);
        return base + (exec.isEmpty() ? "" : "_" + exec) + "." + extension;
    }

    static String sanitize(String value) {
        return value.replaceAll("[^A-Za-z0-9._-]", "_").replaceAll("\\.{2,}", "_");
    }
}
