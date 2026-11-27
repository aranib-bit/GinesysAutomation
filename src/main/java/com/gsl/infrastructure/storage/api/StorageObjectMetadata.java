package com.gsl.infrastructure.storage.api;

import java.time.Instant;

/**
 * What the storage service reports about an object. A field the provider does not supply is null - it is never synthesised. {@code checksum}
 * is provider-supplied metadata (e.g. Content-MD5) and is NOT a SHA-256 unless {@code checksumAlgorithm} says so; an ETag is an identifier, never a
 * content checksum.
 */
public record StorageObjectMetadata(long size, String contentType, String entityTag, String versionId, String checksum,
                                    String checksumAlgorithm, Instant lastModified) {
}
