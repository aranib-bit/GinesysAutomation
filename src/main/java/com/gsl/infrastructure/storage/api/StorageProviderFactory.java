package com.gsl.infrastructure.storage.api;

import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.config.StorageProviderType;

/** Builds the adapter for one profile; each provider type has exactly one factory, registered in {@code StorageProviderRegistry}. */
public interface StorageProviderFactory {

    StorageProviderType getProviderType();

    ObjectStorageProvider create(StorageProfile profile);
}
