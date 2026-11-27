package com.gsl.infrastructure.storage.path;

import com.gsl.infrastructure.storage.api.StorageObjectLocation;
import com.gsl.infrastructure.storage.attachment.AttachmentMetadata;
import com.gsl.infrastructure.storage.config.StorageProfile;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves a key from the configured template of its strategy ({@code storage.profile.<p>.path.<strategy>.template}). Only an allow-listed set of
 * metadata variables may appear: no expression evaluation, no reflection. A variable whose value is empty is an error (an empty segment would point
 * at a different object).
 *
 * <p>Variables: {enterpriseId} {instanceId} {entryType} {entryCode} {timestamp} {fileName} {importId} {importType} {storedObjectKey}.
 */
public final class TemplatePathStrategy implements StoragePathStrategy {

    private static final Pattern VAR = Pattern.compile("\\{([A-Za-z]+)}");

    private static final Map<String, Function<AttachmentMetadata, String>> VARIABLES = Map.of(
            "enterpriseId", AttachmentMetadata::getEnterpriseId,
            "instanceId", AttachmentMetadata::getInstanceId,
            "entryType", AttachmentMetadata::getEntryType,
            "entryCode", AttachmentMetadata::getEntryCode,
            "timestamp", AttachmentMetadata::getTimestamp,
            "fileName", AttachmentMetadata::getFileName,
            "importId", AttachmentMetadata::getImportId,
            "importType", AttachmentMetadata::getImportType,
            "storedObjectKey", AttachmentMetadata::getStoredObjectKey);

    private final String strategyName;

    public TemplatePathStrategy(String strategyName) {
        this.strategyName = strategyName;
    }

    @Override
    public String getStrategyName() {
        return strategyName;
    }

    @Override
    public StorageObjectLocation resolve(AttachmentMetadata metadata, StorageProfile profile) {
        StorageProfile.PathRule rule = profile.pathRule(strategyName);
        if (rule.template().isBlank()) {
            throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                    "[Storage] path strategy '" + strategyName + "' of profile '" + profile.name() + "' has no template");
        }
        String key = render(rule.template(), metadata);
        return new StorageObjectLocation(profile.name(), profile.namespaceFor(rule.namespaceCategory()), ObjectKeys.validate(key));
    }

    /** Renders a template; unknown variable or empty value throws. Public for unit tests. */
    public static String render(String template, AttachmentMetadata metadata) {
        Matcher m = VAR.matcher(template);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String name = m.group(1);
            Function<AttachmentMetadata, String> getter = VARIABLES.get(name);
            if (getter == null) {
                throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                        "[Storage] path template uses unsupported variable {" + name + "} (allowed: " + VARIABLES.keySet() + ")");
            }
            String value = getter.apply(metadata);
            if (value == null || value.isBlank()) {
                throw new StorageException.Configuration(StorageValidationStatus.PATH_MISMATCH,
                        "[Storage] path variable {" + name + "} has no value in the ERP attachment metadata");
            }
            m.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        m.appendTail(out);
        String rendered = out.toString();
        if (rendered.indexOf('{') >= 0 || rendered.indexOf('}') >= 0) {
            throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                    "[Storage] path template '" + template + "' has a malformed or unsupported {placeholder} (allowed: " + VARIABLES.keySet() + ")");
        }
        return rendered;
    }
}
