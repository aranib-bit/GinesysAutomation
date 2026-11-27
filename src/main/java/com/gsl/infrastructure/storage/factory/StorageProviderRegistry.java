package com.gsl.infrastructure.storage.factory;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageProviderFactory;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.config.StorageProviderType;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Maps a provider type to its factory - the same shape as {@code ExecutionProviderRegistry} for browser runs. A profile whose provider has no
 * registered factory (adapter or SDK not packaged) fails fast with {@code PROVIDER_NOT_REGISTERED}; the registry never silently falls back to another provider.
 */
public final class StorageProviderRegistry {

    private final Map<StorageProviderType, StorageProviderFactory> factories = new EnumMap<>(StorageProviderType.class);

    public StorageProviderRegistry(List<StorageProviderFactory> factoryList) {
        for (StorageProviderFactory f : factoryList) {
            if (factories.put(f.getProviderType(), f) != null) {
                throw new IllegalArgumentException("[Storage] two factories registered for " + f.getProviderType());
            }
        }
    }

    public boolean supports(StorageProviderType type) {
        return factories.containsKey(type);
    }

    public ObjectStorageProvider create(StorageProfile profile) {
        StorageProviderFactory factory = factories.get(profile.provider());
        if (factory == null) {
            throw new StorageException.Configuration(StorageValidationStatus.PROVIDER_NOT_REGISTERED,
                    "[Storage] no storage provider factory registered for " + profile.provider() + " (profile '" + profile.name()
                            + "'): the adapter is not packaged in this runtime");
        }
        return factory.create(profile);
    }
}
