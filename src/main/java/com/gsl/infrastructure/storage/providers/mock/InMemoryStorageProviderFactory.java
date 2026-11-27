package com.gsl.infrastructure.storage.providers.mock;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageProviderFactory;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.config.StorageProviderType;

/** Test factory: hands out one shared {@link InMemoryStorageProvider} for a provider type, so registry/manager behaviour can be tested without a cloud. */
public final class InMemoryStorageProviderFactory implements StorageProviderFactory {

    private final StorageProviderType type;
    private final InMemoryStorageProvider provider;

    public InMemoryStorageProviderFactory(StorageProviderType type, InMemoryStorageProvider provider) {
        this.type = type;
        this.provider = provider;
    }

    @Override
    public StorageProviderType getProviderType() {
        return type;
    }

    @Override
    public ObjectStorageProvider create(StorageProfile profile) {
        return provider;
    }
}
