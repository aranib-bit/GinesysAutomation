package com.gsl.infrastructure.storage.providers.azure;

import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.gsl.config.Secrets;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

/**
 * Builds the Azure client for a profile. The authentication mode is a selector in the profile; the credential itself is fetched here, at the moment
 * of use, through {@link Secrets#find} (environment variable, -D or the gitignored secrets.local.properties) and is never stored, logged or reported.
 * <ul>
 *   <li>{@code CONNECTION_STRING}: key {@value #CONNECTION_STRING_KEY} (environment variable AZURE_STORAGE_CONNECTION_STRING).</li>
 *   <li>{@code DEFAULT_CREDENTIAL}: Microsoft Entra via DefaultAzureCredential (az login locally, managed identity / service principal on a
 *       build agent) against {@code endpoint} or the standard blob endpoint of {@code account.name}.</li>
 * </ul>
 */
final class AzureAuthenticationFactory {

    static final String CONNECTION_STRING_KEY = "azure.storage.connection.string";

    private AzureAuthenticationFactory() {}

    static BlobServiceClient createServiceClient(StorageProfile profile) {
        String mode = profile.authMode() == null ? "" : profile.authMode().trim().toUpperCase();
        switch (mode) {
            case "CONNECTION_STRING": {
                String connectionString = Secrets.find(CONNECTION_STRING_KEY).orElseThrow(() -> new StorageException.Configuration(
                        StorageValidationStatus.CONFIGURATION_ERROR,
                        "[Storage] auth mode CONNECTION_STRING needs the secret '" + CONNECTION_STRING_KEY
                                + "' (environment variable AZURE_STORAGE_CONNECTION_STRING, or env/<env>/secrets.local.properties)"));
                return new BlobServiceClientBuilder().connectionString(connectionString).buildClient();
            }
            case "DEFAULT_CREDENTIAL": {
                return new BlobServiceClientBuilder().endpoint(endpoint(profile))
                        .credential(new DefaultAzureCredentialBuilder().build()).buildClient();
            }
            default:
                throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                        "[Storage] profile '" + profile.name() + "' has unsupported Azure auth mode '" + profile.authMode()
                                + "' (supported: CONNECTION_STRING, DEFAULT_CREDENTIAL)");
        }
    }

    static String endpoint(StorageProfile profile) {
        String explicit = profile.connectionValue("endpoint");
        if (explicit != null) return explicit;
        String account = profile.connectionValue("account.name");
        if (account == null) {
            throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                    "[Storage] profile '" + profile.name() + "' has neither endpoint nor account.name");
        }
        return "https://" + account + ".blob.core.windows.net";
    }
}
