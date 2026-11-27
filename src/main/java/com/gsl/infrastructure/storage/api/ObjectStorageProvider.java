package com.gsl.infrastructure.storage.api;

import java.io.InputStream;

/**
 * The only thing the validation code knows about a cloud. READ-ONLY by construction: there is no upload, delete, move or overwrite method, and a unit
 * test asserts that none is ever added.
 *
 * <p>Contract for every adapter (Azure, AWS, in-memory): a confirmed missing object throws {@code StorageObjectNotFoundException}; authentication,
 * authorization, timeout and network failures throw their own exception types - an authorization failure is never reported as "missing". No SDK type
 * appears in this interface or in anything that calls it.
 */
public interface ObjectStorageProvider extends AutoCloseable {

    /** Properties of the exact object. */
    StorageObjectMetadata getMetadata(StorageObjectLocation location);

    /** The object's bytes as a plain stream; the caller closes it. Never loads the whole object into memory. */
    InputStream openStream(StorageObjectLocation location);

    String getProviderName();

    default boolean isAvailable() {
        return true;
    }

    @Override
    default void close() {
        // provider-owned resources, when any
    }
}
