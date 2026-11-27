package com.tests.storage;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.api.StorageObjectMetadata;
import com.gsl.infrastructure.storage.result.StorageException;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/**
 * The behaviour EVERY storage adapter must show (blueprint section 18.2). Subclasses supply an adapter plus a way to place a fixture object; the same
 * suite then runs against the in-memory provider (always) and against Azure / AWS test storage (integration, when credentials exist).
 */
public abstract class ObjectStorageProviderContract {

    /** The adapter under test. */
    protected abstract ObjectStorageProvider provider();

    /** Places an object in the test storage and returns where it is. */
    protected abstract StorageObjectLocation givenObject(byte[] bytes, String contentType);

    /** A location in a namespace that exists but holds no such object. */
    protected abstract StorageObjectLocation missingObject();

    /** A location in a namespace that does not exist. */
    protected abstract StorageObjectLocation missingNamespace();

    @Test
    public void existingObjectReturnsMetadata() {
        byte[] bytes = "contract-bytes".getBytes();
        StorageObjectLocation loc = givenObject(bytes, "text/plain");
        StorageObjectMetadata m = provider().getMetadata(loc);
        Assert.assertEquals(m.size(), bytes.length);
    }

    @Test
    public void streamReturnsExactBytes() throws IOException {
        byte[] bytes = new byte[300_000];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) (i * 31);
        StorageObjectLocation loc = givenObject(bytes, "application/octet-stream");
        try (InputStream in = provider().openStream(loc)) {
            Assert.assertTrue(Arrays.equals(in.readAllBytes(), bytes), "the stream must return exactly the stored bytes");
        }
    }

    @Test
    public void missingObjectIsClassifiedAsNotFound() {
        try {
            provider().getMetadata(missingObject());
            Assert.fail("expected NotFound");
        } catch (StorageException.NotFound expected) {
            // ok
        }
    }

    @Test
    public void missingNamespaceIsClassifiedAsNamespaceNotFound() {
        try {
            provider().getMetadata(missingNamespace());
            Assert.fail("expected NamespaceNotFound");
        } catch (StorageException.NamespaceNotFound expected) {
            // ok
        }
    }

    @Test
    public void closeIsSafeToCallTwice() {
        ObjectStorageProvider p = provider();
        p.close();
        p.close();
    }
}
