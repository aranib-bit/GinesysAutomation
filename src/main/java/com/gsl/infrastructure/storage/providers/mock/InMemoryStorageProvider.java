package com.gsl.infrastructure.storage.providers.mock;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.api.StorageObjectMetadata;
import com.gsl.infrastructure.storage.result.StorageException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Deterministic fake storage for unit tests and the provider contract suite: objects live in a map, and faults (missing namespace, authorization
 * denial, transient network failures, truncated streams) can be injected per object. It is a test fixture - production code never registers it - and it
 * is as read-only as the interface: objects are put in by the TEST through {@link #put}, never by the validation code.
 */
public final class InMemoryStorageProvider implements ObjectStorageProvider {

    private record Stored(byte[] bytes, String contentType) {}

    private final Map<String, Stored> objects = new ConcurrentHashMap<>();
    private final Set<String> knownNamespaces = ConcurrentHashMap.newKeySet();
    private final Set<String> denied = ConcurrentHashMap.newKeySet();
    private final Map<String, Integer> truncateAfter = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> transientFailures = new ConcurrentHashMap<>();
    private final AtomicInteger metadataCalls = new AtomicInteger();
    private final AtomicInteger streamCalls = new AtomicInteger();
    private volatile boolean closed;

    private static String id(StorageObjectLocation l) {
        return l.namespace() + "/" + l.objectKey();
    }

    // ---- test fixture setup (not part of the provider interface) ----
    public InMemoryStorageProvider put(StorageObjectLocation location, byte[] bytes, String contentType) {
        knownNamespaces.add(location.namespace());
        objects.put(id(location), new Stored(bytes.clone(), contentType));
        return this;
    }

    public InMemoryStorageProvider addNamespace(String namespace) {
        knownNamespaces.add(namespace);
        return this;
    }

    /** Reading this object is forbidden (403): must never look like "missing". */
    public InMemoryStorageProvider deny(StorageObjectLocation location) {
        denied.add(id(location));
        return this;
    }

    /** The stream of this object breaks after {@code bytes} bytes. */
    public InMemoryStorageProvider truncateAfter(StorageObjectLocation location, int bytes) {
        truncateAfter.put(id(location), bytes);
        return this;
    }

    /** The next {@code times} metadata calls for this object fail with a transient network error. */
    public InMemoryStorageProvider failTransiently(StorageObjectLocation location, int times) {
        transientFailures.put(id(location), new AtomicInteger(times));
        return this;
    }

    public int metadataCalls() {
        return metadataCalls.get();
    }

    public int streamCalls() {
        return streamCalls.get();
    }

    public boolean isClosed() {
        return closed;
    }

    // ---- ObjectStorageProvider ----
    @Override
    public StorageObjectMetadata getMetadata(StorageObjectLocation location) {
        metadataCalls.incrementAndGet();
        AtomicInteger left = transientFailures.get(id(location));
        if (left != null && left.getAndDecrement() > 0) {
            throw new StorageException.Connection("in-memory transient failure", null);
        }
        Stored s = locate(location);
        return new StorageObjectMetadata(s.bytes().length, s.contentType(), "etag-" + s.bytes().length, null, null, null, Instant.EPOCH);
    }

    @Override
    public InputStream openStream(StorageObjectLocation location) {
        streamCalls.incrementAndGet();
        Stored s = locate(location);
        Integer cut = truncateAfter.get(id(location));
        if (cut == null) return new ByteArrayInputStream(s.bytes());
        return new InputStream() {
            private int pos;

            @Override
            public int read() throws IOException {
                if (pos >= cut) throw new IOException("connection reset after " + cut + " bytes");
                return pos < s.bytes().length ? s.bytes()[pos++] & 0xFF : -1;
            }
        };
    }

    private Stored locate(StorageObjectLocation location) {
        if (!knownNamespaces.contains(location.namespace())) {
            throw new StorageException.NamespaceNotFound("namespace '" + location.namespace() + "' does not exist");
        }
        if (denied.contains(id(location))) {
            throw new StorageException.Authorization("access to the object is denied", null);
        }
        Stored s = objects.get(id(location));
        if (s == null) throw new StorageException.NotFound("object not found: " + location.objectKey());
        return s;
    }

    @Override
    public String getProviderName() {
        return "IN_MEMORY";
    }

    @Override
    public void close() {
        closed = true;
    }
}
