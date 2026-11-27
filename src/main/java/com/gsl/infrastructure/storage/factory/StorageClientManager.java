package com.gsl.infrastructure.storage.factory;

import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One provider (and therefore one SDK client) per profile, created lazily and thread-safely, reused by every test, closed at framework shutdown.
 * No "current" profile / namespace field exists: callers pass the profile name, so parallel TestNG threads cannot interfere. Credentials are never
 * cached here - the SDK's own credential providers handle refresh.
 */
public final class StorageClientManager implements AutoCloseable {

    private final StorageProviderRegistry registry;
    private final Map<String, StorageProfile> profiles;
    private final Map<String, ObjectStorageProvider> providers = new ConcurrentHashMap<>();

    public StorageClientManager(StorageProviderRegistry registry, Map<String, StorageProfile> profiles) {
        this.registry = registry;
        this.profiles = Map.copyOf(profiles);
    }

    public StorageProfile profile(String name) {
        StorageProfile profile = name == null ? null : profiles.get(name);
        if (profile == null) {
            throw new StorageException.Configuration(StorageValidationStatus.PROFILE_NOT_FOUND,
                    "[Storage] storage profile '" + name + "' is not configured (known: " + profiles.keySet() + ")");
        }
        return profile;
    }

    /** The shared provider of a profile; {@code computeIfAbsent} makes creation thread-safe and happen once. */
    public ObjectStorageProvider getProvider(String profileName) {
        StorageProfile profile = profile(profileName);
        return providers.computeIfAbsent(profile.name(), n -> registry.create(profile));
    }

    @Override
    public void close() {
        providers.values().forEach(p -> {
            try {
                p.close();
            } catch (RuntimeException ignored) {
                // closing must never fail a run
            }
        });
        providers.clear();
    }
}
