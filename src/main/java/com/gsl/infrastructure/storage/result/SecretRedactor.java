package com.gsl.infrastructure.storage.result;

import java.util.regex.Pattern;

/**
 * Removes storage secrets from any text before it reaches a log, report or exception message: Azure connection strings and account keys, SAS
 * signatures and tokens, AWS access/secret/session keys, bearer tokens and Authorization headers, and the query string of any URL (where signed
 * URLs carry their signature).
 */
public final class SecretRedactor {

    public static final String MASK = "[REDACTED]";

    private static final Pattern[] PATTERNS = {
            Pattern.compile("(?i)(AccountKey|SharedAccessKey|SharedAccessSignature|SAS|Password|Pwd)\\s*=\\s*[^;\\s\"']+"),
            Pattern.compile("(?i)(DefaultEndpointsProtocol|EndpointSuffix|BlobEndpoint|QueueEndpoint|TableEndpoint|FileEndpoint)\\s*=\\s*[^;\\s\"']+"),
            Pattern.compile("(?i)([?&](sig|sv|se|sp|spr|srt|ss|st|sr|skoid|sktid|X-Amz-Signature|X-Amz-Credential|X-Amz-Security-Token)=)[^&\\s\"']+"),
            Pattern.compile("(?i)(Authorization|x-ms-copy-source-authorization)\\s*[:=]\\s*[^\\r\\n]+"),
            Pattern.compile("(?i)\\bBearer\\s+[A-Za-z0-9._~+/=-]+"),
            Pattern.compile("\\b(AKIA|ASIA)[A-Z0-9]{16}\\b"),
            Pattern.compile("(?i)(aws_secret_access_key|aws_session_token|secretaccesskey|sessiontoken)\\s*[=:]\\s*[^\\s\"']+"),
            Pattern.compile("(?<![A-Za-z0-9+/])[A-Za-z0-9+/]{86}==(?![A-Za-z0-9+/=])")
    };

    private SecretRedactor() {}

    public static String redact(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String out = text;
        for (Pattern p : PATTERNS) {
            out = p.matcher(out).replaceAll(m -> {
                String g1 = m.groupCount() >= 1 ? m.group(1) : null;
                // keep the "[?&]name=" lead-in of query parameters, mask only the value
                if (g1 != null && (g1.startsWith("?") || g1.startsWith("&"))) {
                    return java.util.regex.Matcher.quoteReplacement(g1 + MASK);
                }
                return MASK;
            });
        }
        return out;
    }
}
