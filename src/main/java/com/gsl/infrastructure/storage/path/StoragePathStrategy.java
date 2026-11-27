package com.gsl.infrastructure.storage.path;

import com.gsl.infrastructure.storage.attachment.AttachmentMetadata;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.api.StorageObjectLocation;

/** Turns ERP attachment metadata into the namespace + exact key of the object. A complex or conditional convention gets its own implementation. */
public interface StoragePathStrategy {

    String getStrategyName();

    StorageObjectLocation resolve(AttachmentMetadata metadata, StorageProfile profile);
}
