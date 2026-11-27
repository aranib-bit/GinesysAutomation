package com.gsl.infrastructure.storage.config;

/** The cloud providers the module can talk to. AWS_S3 is declared now; its adapter is a later phase (a profile selecting it fails fast until then). */
public enum StorageProviderType {
    AZURE_BLOB,
    AWS_S3
}
