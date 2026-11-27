package com.gsl.infrastructure.storage.path;

import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.attachment.AttachmentMetadata;
import com.gsl.infrastructure.storage.config.StorageProfile;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps an attachment's logical category to its path strategy, then to the physical namespace and exact key of the active profile. Strategies are
 * template-based by default (one per configured {@code path.<name>} group); a custom {@link StoragePathStrategy} can be registered for a convention a
 * template cannot express.
 */
public final class AttachmentLocationResolver {

    /** The resolved location and whether it agrees with the key the ERP itself stored (PATH_MISMATCH when it does not). */
    public record Resolution(StorageObjectLocation location, boolean pathMatchesStoredKey, String storedKey) {}

    private final Map<String, StoragePathStrategy> custom = new HashMap<>();

    public AttachmentLocationResolver register(StoragePathStrategy strategy) {
        custom.put(strategy.getStrategyName(), strategy);
        return this;
    }

    public StorageObjectLocation resolve(AttachmentMetadata metadata, StorageProfile profile) {
        String name = metadata.getCategory().strategyName();
        StoragePathStrategy strategy = custom.getOrDefault(name, new TemplatePathStrategy(name));
        return strategy.resolve(metadata, profile);
    }

    /** As {@link #resolve} plus the consistency check against the ERP-stored key (when the ERP stored one). */
    public Resolution resolveChecked(AttachmentMetadata metadata, StorageProfile profile) {
        StorageObjectLocation location = resolve(metadata, profile);
        String stored = metadata.getStoredObjectKey();
        // The ERP stores the key inside its tenant folders ({enterprise}/{instance}/<stored key>): the resolved key may carry a prefix, never a different tail.
        boolean matches = stored == null || stored.isBlank() || stored.equals(location.objectKey()) || location.objectKey().endsWith("/" + stored);
        return new Resolution(location, matches, stored);
    }
}
