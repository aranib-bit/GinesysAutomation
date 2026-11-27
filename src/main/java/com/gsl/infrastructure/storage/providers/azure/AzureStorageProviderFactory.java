package com.gsl.infrastructure.storage.providers.azure;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageProviderFactory;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.config.StorageProviderType;

/** Builds the Azure Blob adapter for a profile (account/endpoint/auth mode); the credential is resolved inside {@link AzureAuthenticationFactory}. */
public final class AzureStorageProviderFactory implements StorageProviderFactory {

    @Override
    public StorageProviderType getProviderType() {
        return StorageProviderType.AZURE_BLOB;
    }

    @Override
    public ObjectStorageProvider create(StorageProfile profile) {
        return new AzureBlobStorageProvider(AzureAuthenticationFactory.createServiceClient(profile), profile.name());
    }
}
