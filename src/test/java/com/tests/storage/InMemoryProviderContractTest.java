package com.tests.storage;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.providers.mock.InMemoryStorageProvider;

import java.util.concurrent.atomic.AtomicInteger;

/** Runs the provider contract against the in-memory provider (fast, deterministic, no cloud). */
public class InMemoryProviderContractTest extends ObjectStorageProviderContract {

    private final InMemoryStorageProvider provider = new InMemoryStorageProvider().addNamespace("ns");
    private final AtomicInteger seq = new AtomicInteger();

    @Override
    protected ObjectStorageProvider provider() {
        return provider;
    }

    @Override
    protected StorageObjectLocation givenObject(byte[] bytes, String contentType) {
        StorageObjectLocation loc = new StorageObjectLocation("p", "ns", "TYPE/1/" + seq.incrementAndGet() + "/file.bin");
        provider.put(loc, bytes, contentType);
        return loc;
    }

    @Override
    protected StorageObjectLocation missingObject() {
        return new StorageObjectLocation("p", "ns", "TYPE/1/0/none.bin");
    }

    @Override
    protected StorageObjectLocation missingNamespace() {
        return new StorageObjectLocation("p", "no-such-namespace", "TYPE/1/0/none.bin");
    }
}
