package com.gsl.infrastructure.storage.providers.azure;

import com.azure.core.exception.HttpResponseException;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.BlobStorageException;
import com.gsl.infrastructure.storage.api.ObjectStorageProvider;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.api.StorageObjectMetadata;
import com.gsl.infrastructure.storage.result.SecretRedactor;
import com.gsl.infrastructure.storage.result.StorageException;

import java.io.InputStream;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Azure Blob adapter (read-only): exact-object properties and a streaming download. The ONLY class family that may import {@code com.azure.*}; it hands
 * the common module plain records and {@code InputStream}s. Errors are translated, never swallowed:
 * 404 + BlobNotFound = missing object; 404 + ContainerNotFound = missing namespace; 401 = authentication; 403 = authorization (never "missing");
 * timeouts and connection resets = transient connection errors. Messages pass through {@link SecretRedactor}.
 */
final class AzureBlobStorageProvider implements ObjectStorageProvider {

    private final BlobServiceClient service;
    private final String profileName;

    AzureBlobStorageProvider(BlobServiceClient service, String profileName) {
        this.service = service;
        this.profileName = profileName;
    }

    private BlobClient blob(StorageObjectLocation location) {
        BlobContainerClient container = service.getBlobContainerClient(location.namespace());
        return container.getBlobClient(location.objectKey());      // the key is passed as-is: no re-encoding, no normalising
    }

    @Override
    public StorageObjectMetadata getMetadata(StorageObjectLocation location) {
        try {
            BlobProperties p = blob(location).getProperties();
            byte[] md5 = p.getContentMd5();
            return new StorageObjectMetadata(p.getBlobSize(), p.getContentType(), p.getETag(), p.getVersionId(),
                    md5 == null ? null : Base64.getEncoder().encodeToString(md5), md5 == null ? null : "MD5(base64)",
                    p.getLastModified() == null ? null : p.getLastModified().toInstant());
        } catch (RuntimeException e) {
            throw translate(e, location);
        }
    }

    @Override
    public InputStream openStream(StorageObjectLocation location) {
        try {
            return blob(location).openInputStream();
        } catch (RuntimeException e) {
            throw translate(e, location);
        }
    }

    @Override
    public String getProviderName() {
        return "AZURE_BLOB";
    }

    private StorageException translate(RuntimeException e, StorageObjectLocation location) {
        if (e instanceof StorageException se) return se;
        String where = "profile '" + profileName + "', namespace '" + location.namespace() + "'";
        if (e instanceof BlobStorageException b) {
            int status = b.getStatusCode();
            String code = b.getErrorCode() == null ? "" : b.getErrorCode().toString();
            if (status == 404) {
                return "ContainerNotFound".equalsIgnoreCase(code)
                        ? new StorageException.NamespaceNotFound("container not found (" + where + ")")
                        : new StorageException.NotFound("object not found (" + where + ", key '" + location.objectKey() + "')");
            }
            if (status == 401) return new StorageException.Authentication("Azure rejected the credentials (401) (" + where + ")", e);
            if (status == 403) return new StorageException.Authorization("Azure denied access (403) (" + where + ")", e);
            if (status == 408 || status == 429 || status >= 500) {
                return new StorageException.Connection("Azure service problem, HTTP " + status + " (" + where + ")", e);
            }
            return new StorageException(com.gsl.infrastructure.storage.result.StorageValidationStatus.UNKNOWN_STORAGE_ERROR,
                    "Azure returned HTTP " + status + " " + code + " (" + where + ")", e);
        }
        if (e instanceof HttpResponseException h && h.getResponse() != null) {
            int status = h.getResponse().getStatusCode();
            if (status == 401) return new StorageException.Authentication("Azure rejected the credentials (401) (" + where + ")", e);
            if (status == 403) return new StorageException.Authorization("Azure denied access (403) (" + where + ")", e);
        }
        Throwable root = e;
        while (root.getCause() != null) root = root.getCause();
        if (root instanceof java.util.concurrent.TimeoutException || root instanceof java.net.SocketTimeoutException) {
            return new StorageException.Timeout("timed out talking to Azure (" + where + ")", e);
        }
        if (root instanceof java.io.IOException) {
            return new StorageException.Connection("network problem talking to Azure (" + where + ")", e);
        }
        return new StorageException(com.gsl.infrastructure.storage.result.StorageValidationStatus.UNKNOWN_STORAGE_ERROR,
                SecretRedactor.redact("unexpected Azure client error (" + e.getClass().getSimpleName() + ") (" + where + ")"), e);
    }
}
