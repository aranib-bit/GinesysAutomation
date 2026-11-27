package com.gsl.infrastructure.storage.config;

import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

import java.util.Map;

/**
 * One named storage environment: which provider, how it connects, which logical namespaces map to which physical container / bucket, and the path
 * strategies. Contains NO secret: {@code authMode} is only a selector, the credential itself is looked up by the adapter through
 * {@code com.gsl.config.Secrets}.
 *
 * @param connection  non-secret connection facts (account.name, endpoint, region, hns.enabled), placeholders already resolved
 * @param namespaces  logical category name (DOCUMENT_FINAL ...) -> physical container / bucket
 * @param pathRules   strategy name -> (namespace category, key template)
 */
public record StorageProfile(String name, StorageProviderType provider, String authMode, Map<String, String> connection,
                             Map<String, String> namespaces, Map<String, PathRule> pathRules) {

    /** A path strategy as configured: which logical namespace it writes under and the key template. */
    public record PathRule(String namespaceCategory, String template) {}

    public StorageProfile {
        connection = Map.copyOf(connection);
        namespaces = Map.copyOf(namespaces);
        pathRules = Map.copyOf(pathRules);
    }

    /** The physical namespace for a logical category; a blank mapping is a configuration error, never a guess. */
    public String namespaceFor(String category) {
        String ns = namespaces.get(category);
        if (ns == null || ns.isBlank()) {
            throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                    "[Storage] profile '" + name + "' has no namespace mapped for category " + category);
        }
        return ns;
    }

    public String connectionValue(String key) {
        String v = connection.get(key);
        return v == null || v.isBlank() ? null : v;
    }

    public PathRule pathRule(String strategy) {
        PathRule rule = pathRules.get(strategy);
        if (rule == null) {
            throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                    "[Storage] profile '" + name + "' has no path strategy '" + strategy + "'");
        }
        return rule;
    }
}
