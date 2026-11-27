package com.gsl.infrastructure.storage;

import com.gsl.config.ConfigFactory;
import com.gsl.config.StorageConfig;
import com.gsl.infrastructure.storage.api.StorageProviderFactory;
import com.gsl.infrastructure.storage.config.StorageConfigLoader;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.factory.StorageClientManager;
import com.gsl.infrastructure.storage.factory.StorageProviderRegistry;
import com.gsl.infrastructure.storage.integrity.ObjectStorageValidationService;
import com.gsl.infrastructure.storage.integrity.StorageValidationMode;
import com.gsl.infrastructure.storage.path.AttachmentLocationResolver;
import com.gsl.infrastructure.storage.providers.azure.AzureStorageProviderFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Process-wide wiring of the storage module: the factories packaged in this runtime, the profiles from configuration, ONE client manager (so SDK
 * clients are reused by every test) and the validation service. Built lazily and thread-safely on first use; {@link #shutdown()} closes the clients.
 * Tests and the verifier get everything from here, so nothing outside {@code providers.*} names a cloud.
 */
public final class StorageRuntime {

    private static volatile StorageRuntime instance;

    private final StorageClientManager clients;
    private final ObjectStorageValidationService validation;
    private final AttachmentLocationResolver resolver = new AttachmentLocationResolver();
    private final Map<String, StorageProfile> profiles;

    private StorageRuntime(Map<String, StorageProfile> profiles, List<StorageProviderFactory> factories) {
        this.profiles = profiles;
        this.clients = new StorageClientManager(new StorageProviderRegistry(factories), profiles);
        this.validation = new ObjectStorageValidationService(clients);
    }

    /** The adapters packaged in this runtime. AWS S3 is added here when its adapter exists; until then an AWS profile fails with PROVIDER_NOT_REGISTERED. */
    private static List<StorageProviderFactory> packagedFactories() {
        List<StorageProviderFactory> list = new ArrayList<>();
        list.add(new AzureStorageProviderFactory());
        return list;
    }

    public static StorageRuntime get() {
        StorageRuntime r = instance;
        if (r == null) {
            synchronized (StorageRuntime.class) {
                r = instance;
                if (r == null) {
                    r = new StorageRuntime(StorageConfigLoader.loadProfiles(), packagedFactories());
                    instance = r;
                }
            }
        }
        return r;
    }

    /** For tests: replace the runtime with a prepared one (null resets). */
    public static synchronized void install(StorageRuntime runtime) {
        if (instance != null) instance.clients.close();
        instance = runtime;
    }

    public static StorageRuntime of(Map<String, StorageProfile> profiles, List<StorageProviderFactory> factories) {
        return new StorageRuntime(profiles, factories);
    }

    public static synchronized void shutdown() {
        if (instance != null) {
            instance.clients.close();
            instance = null;
        }
    }

    public StorageClientManager clients() {
        return clients;
    }

    public ObjectStorageValidationService validation() {
        return validation;
    }

    public AttachmentLocationResolver resolver() {
        return resolver;
    }

    public StorageProfile profile(String name) {
        return clients.profile(name);
    }

    /** The configured validation tunables. */
    public static ObjectStorageValidationService.Settings settings(StorageConfig cfg) {
        return new ObjectStorageValidationService.Settings(StorageValidationMode.parse(cfg.validationMode()), cfg.timeoutSeconds(),
                cfg.retryCount(), cfg.retryIntervalMillis(), cfg.verifySourceChecksum());
    }

    public static StorageConfig config() {
        return ConfigFactory.getStorageConfig();
    }
}
