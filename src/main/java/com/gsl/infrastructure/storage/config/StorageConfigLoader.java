package com.gsl.infrastructure.storage.config;

import com.gsl.config.EnvResolver;
import com.gsl.config.Secrets;
import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the keyed part of the storage configuration ({@code storage.profile.<name>.*}) from the same properties files as {@code StorageConfig}:
 * {@code config/storage.properties}, overridden by {@code env/<env>/storage.properties}, overridden by {@code -Dstorage.*}. Key scheme:
 * <pre>
 * storage.profile.&lt;p&gt;.provider                 AZURE_BLOB | AWS_S3
 * storage.profile.&lt;p&gt;.account.name / .endpoint / .region / .hns.enabled     non-secret connection facts
 * storage.profile.&lt;p&gt;.auth.mode                CONNECTION_STRING | DEFAULT_CREDENTIAL | DEFAULT_CREDENTIAL_CHAIN
 * storage.profile.&lt;p&gt;.namespace.&lt;CATEGORY&gt;    logical category -> physical container / bucket
 * storage.profile.&lt;p&gt;.path.&lt;strategy&gt;.namespace / .template
 * </pre>
 * A value of the form {@code ${NAME}} is resolved through {@link Secrets#find} (environment variable, -D or secrets.local.properties); an unresolved
 * placeholder becomes blank (a blank namespace is reported as a configuration error when used, never guessed). No secret is stored in these files.
 */
public final class StorageConfigLoader {

    private static final String PREFIX = "storage.profile.";
    private static final Pattern PLACEHOLDER = Pattern.compile("^\\$\\{([A-Za-z0-9_.]+)}$");
    private static final java.util.Set<String> CONNECTION_KEYS = java.util.Set.of("account.name", "endpoint", "region", "hns.enabled");

    private StorageConfigLoader() {}

    /** The raw merged properties (config, then env override, then -D storage.* keys). */
    public static Properties mergedProperties() {
        Properties merged = new Properties();
        load(merged, Paths.get(System.getProperty("user.dir"), "src", "test", "resources", "config", "storage.properties"));
        load(merged, EnvResolver.envDir().resolve("storage.properties"));
        System.getProperties().stringPropertyNames().stream().filter(k -> k.startsWith("storage."))
                .forEach(k -> merged.setProperty(k, System.getProperty(k)));
        return merged;
    }

    public static Map<String, StorageProfile> loadProfiles() {
        return parse(mergedProperties());
    }

    /** Parses profiles from raw properties (public so unit tests need no files). */
    public static Map<String, StorageProfile> parse(Properties props) {
        TreeSet<String> names = new TreeSet<>();
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith(PREFIX)) {
                String rest = key.substring(PREFIX.length());
                int dot = rest.indexOf('.');
                if (dot > 0) names.add(rest.substring(0, dot));
            }
        }
        Map<String, StorageProfile> profiles = new LinkedHashMap<>();
        for (String name : names) {
            profiles.put(name, parseProfile(name, props));
        }
        return profiles;
    }

    private static StorageProfile parseProfile(String name, Properties props) {
        String base = PREFIX + name + ".";
        String providerText = value(props, base + "provider");
        if (providerText.isBlank()) {
            throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                    "[Storage] profile '" + name + "' has no provider");
        }
        StorageProviderType provider;
        try {
            provider = StorageProviderType.valueOf(providerText.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR,
                    "[Storage] profile '" + name + "' has unknown provider '" + providerText + "'");
        }
        Map<String, String> connection = new LinkedHashMap<>();
        for (String k : CONNECTION_KEYS) connection.put(k, value(props, base + k));
        Map<String, String> namespaces = new LinkedHashMap<>();
        Map<String, String[]> pathParts = new LinkedHashMap<>();
        for (String key : props.stringPropertyNames()) {
            if (!key.startsWith(base)) continue;
            String rest = key.substring(base.length());
            if (rest.startsWith("namespace.")) {
                namespaces.put(rest.substring("namespace.".length()), value(props, key));
            } else if (rest.startsWith("path.")) {
                String[] seg = rest.substring("path.".length()).split("\\.", 2);
                if (seg.length == 2) {
                    String[] parts = pathParts.computeIfAbsent(seg[0], s -> new String[2]);
                    if (seg[1].equals("namespace")) parts[0] = value(props, key);
                    else if (seg[1].equals("template")) parts[1] = props.getProperty(key, "").trim();
                }
            }
        }
        Map<String, StorageProfile.PathRule> rules = new LinkedHashMap<>();
        pathParts.forEach((s, p) -> rules.put(s, new StorageProfile.PathRule(p[0] == null ? "" : p[0], p[1] == null ? "" : p[1])));
        return new StorageProfile(name, provider, value(props, base + "auth.mode"), connection, namespaces, rules);
    }

    /** Property value with a {@code ${NAME}} reference resolved through Secrets; blank when absent or unresolved. */
    static String value(Properties props, String key) {
        String raw = props.getProperty(key, "").trim();
        Matcher m = PLACEHOLDER.matcher(raw);
        if (m.matches()) {
            return Secrets.find(m.group(1)).orElse("");
        }
        return raw;
    }

    private static void load(Properties target, Path file) {
        if (!Files.isRegularFile(file)) return;
        try (InputStream in = Files.newInputStream(file)) {
            target.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("[Storage] cannot read " + file + ": " + e.getMessage(), e);
        }
    }
}
