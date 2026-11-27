package com.gsl.infrastructure.storage.api;

/**
 * Where ONE physical object lives: the storage profile, the namespace (Azure container / AWS bucket after logical-namespace resolution) and the
 * complete object key (never just a folder prefix). Provider-neutral: no Azure/AWS type, no container/blob vocabulary.
 */
public record StorageObjectLocation(String profileName, String namespace, String objectKey) {

    public StorageObjectLocation {
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("[Storage] namespace must not be blank");
        }
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("[Storage] objectKey must not be blank");
        }
    }
}
