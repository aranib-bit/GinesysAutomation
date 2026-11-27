package com.gsl.api.validator.schema;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gsl.validation.ApiValidationLevel;
import com.gsl.validation.ApiValidationLevel.Severity;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Validates an API request or response body against its JSON Schema (draft-07) and turns the outcome into one {@link SchemaCheck} per rule
 * the schema performs - passes included - so the report shows what was verified, not only what failed.
 *
 * <p>Schemas are external files, {@code api-schemas/<METHOD>_<path>.<request|response>.schema.json}, one per endpoint side; a call with no
 * schema file is reported as not covered. Whether a failed rule fails the test is decided by {@link ApiValidationLevel} and the rule's severity.
 */
public final class ApiSchemaValidator {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final JsonSchemaFactory FACTORY = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
    private static final Map<String, Optional<Loaded>> CACHE = new ConcurrentHashMap<>();
    private static final Pattern INDEX = Pattern.compile("\\[\\d+]");

    private ApiSchemaValidator() {}

    private record Loaded(String file, JsonSchema schema, List<SchemaRule> rules) {}

    /** The schema key of a call side, e.g. {@code POST_Finance_api_vouchers_ap.response}; the query string is ignored. */
    public static String keyOf(String method, String urlOrPath, String side) {
        String path = urlOrPath == null ? "" : urlOrPath.replaceFirst("^https?://[^/]+", "");
        int q = path.indexOf('?');
        if (q >= 0) path = path.substring(0, q);
        return method + "_" + path.replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", "") + "." + side.toLowerCase();
    }

    /** Validates {@code body} for the given call side. Never throws: a body that is not JSON or a broken schema becomes a failed CORE row. */
    public static SchemaCallResult validate(String callLabel, String key, String side, String body, ApiValidationLevel level) {
        return validate(callLabel, key, side, body, level, false);
    }

    /**
     * @param spoiled the body was deliberately made invalid (a refusal scenario's request): rule differences are reported as EXPECTED,
     *                so the report shows what the spoil changed without failing the test
     */
    public static SchemaCallResult validate(String callLabel, String key, String side, String body, ApiValidationLevel level, boolean spoiled) {
        Optional<Loaded> loaded;
        try {
            loaded = load(key);
        } catch (RuntimeException e) {
            // a schema file that cannot be loaded is a framework defect, never silently skipped
            return new SchemaCallResult(callLabel, side, "api-schemas/" + key + ".schema.json", null, List.of(new SchemaCheck("(schema)",
                    SchemaRule.STRUCTURE, "schema file loads", shorten(e.getMessage()), status(level, Severity.CORE), Severity.CORE)));
        }
        if (loaded.isEmpty()) {
            return new SchemaCallResult(callLabel, side, null, "no schema file for " + key, List.of());
        }
        Loaded l = loaded.get();
        JsonNode json;
        try {
            json = MAPPER.readTree(body == null ? "" : body);
            if (json == null || json.isMissingNode()) throw new IllegalArgumentException("empty body");
        } catch (Exception e) {
            return new SchemaCallResult(callLabel, side, l.file(), null, List.of(new SchemaCheck("(body)", SchemaRule.STRUCTURE,
                    "a JSON document", "not valid JSON: " + shorten(e.getMessage()), status(level, Severity.CORE), Severity.CORE)));
        }
        Set<ValidationMessage> messages;
        try {
            messages = l.schema().validate(json);
        } catch (Exception e) {
            return new SchemaCallResult(callLabel, side, l.file(), null, List.of(new SchemaCheck("(schema)", SchemaRule.STRUCTURE,
                    "schema evaluates", "schema could not be evaluated: " + shorten(e.getMessage()), status(level, Severity.CORE), Severity.CORE)));
        }
        return new SchemaCallResult(callLabel, side, l.file(), spoiled ? "request deliberately spoiled: differences are expected, not failures" : null,
                resolve(l.rules(), messages, level, spoiled));
    }

    /** Pure matching step (unit-tested): rules x violations give one check per rule plus one per violation that matches no rule. */
    static List<SchemaCheck> resolve(List<SchemaRule> rules, Set<ValidationMessage> messages, ApiValidationLevel level) {
        return resolve(rules, messages, level, false);
    }

    static List<SchemaCheck> resolve(List<SchemaRule> rules, Set<ValidationMessage> messages, ApiValidationLevel level, boolean spoiled) {
        Map<String, List<ValidationMessage>> byRule = new LinkedHashMap<>();
        List<ValidationMessage> unmatched = new ArrayList<>();
        Map<String, SchemaRule> ruleByKey = new LinkedHashMap<>();
        for (SchemaRule r : rules) ruleByKey.putIfAbsent(r.key(), r);

        for (ValidationMessage m : messages) {
            SchemaRule hit = matchConditional(rules, m);
            if (hit == null) {
                hit = ruleByKey.get(normalize(m) + "\u0000" + checkTypeOf(m.getType()));
            }
            if (hit == null) unmatched.add(m);
            else byRule.computeIfAbsent(hit.key(), k -> new ArrayList<>()).add(m);
        }

        List<SchemaCheck> out = new ArrayList<>();
        for (SchemaRule r : ruleByKey.values()) {
            List<ValidationMessage> hits = byRule.get(r.key());
            if (hits == null) {
                out.add(new SchemaCheck(r.path(), r.checkType(), r.expected(), "ok", SchemaCheck.Status.PASS, r.severity()));
            } else {
                String actual = shorten(hits.get(0).getMessage()) + (hits.size() > 1 ? "  (+" + (hits.size() - 1) + " more)" : "");
                out.add(new SchemaCheck(r.path(), r.checkType(), r.expected(), actual,
                        spoiled ? SchemaCheck.Status.EXPECTED : status(level, r.severity()), r.severity()));
            }
        }
        for (ValidationMessage m : unmatched) {
            out.add(new SchemaCheck(normalize(m), checkTypeOf(m.getType()), "schema constraint '" + m.getType() + "'", shorten(m.getMessage()),
                    spoiled ? SchemaCheck.Status.EXPECTED : status(level, Severity.CORE), Severity.CORE));
        }
        return out;
    }

    private static SchemaRule matchConditional(List<SchemaRule> rules, ValidationMessage m) {
        String eval = flat(String.valueOf(m.getEvaluationPath())) + "/";
        for (SchemaRule r : rules) {
            // startsWith, not contains: a root rule /allOf/0 must not claim a violation of the item rule /properties/x/items/allOf/0
            if (r.pointer() != null && eval.startsWith(flat(r.pointer()) + "/")) return r;
        }
        return null;
    }

    /** Instance path of a violation as the rules write it: {@code a.b[].c}; a missing required property is {@code parent.property}. */
    static String normalize(ValidationMessage m) {
        String loc = String.valueOf(m.getInstanceLocation());
        loc = loc.startsWith("$") ? loc.substring(1) : loc;
        loc = INDEX.matcher(loc).replaceAll("[]");
        if (loc.startsWith(".")) loc = loc.substring(1);
        if ("required".equals(m.getType()) && m.getProperty() != null) {
            loc = loc.isEmpty() ? m.getProperty() : loc + "." + m.getProperty();
        }
        return loc.isEmpty() ? "(root)" : loc;
    }

    /** Evaluation paths come as {@code $.allOf[0].then} or {@code /allOf/0/then}; flatten both to {@code /allOf/0/then}. */
    static String flat(String p) {
        String s = p.startsWith("$") ? p.substring(1) : p;
        s = s.replaceAll("\\[(\\d+)]", "/$1").replace('.', '/');
        return s.startsWith("/") ? s : "/" + s;
    }

    static String checkTypeOf(String keyword) {
        if (keyword == null) return SchemaRule.CONSTRAINT;
        return switch (keyword) {
            case "type" -> SchemaRule.DATA_TYPE;
            case "required" -> SchemaRule.REQUIRED;
            case "enum", "const" -> SchemaRule.ENUM;
            case "minItems", "maxItems", "items", "contains", "uniqueItems" -> SchemaRule.ARRAY;
            case "properties", "additionalProperties" -> SchemaRule.STRUCTURE;
            default -> SchemaRule.CONSTRAINT;
        };
    }

    private static SchemaCheck.Status status(ApiValidationLevel level, Severity sev) {
        return level.blocks(sev) ? SchemaCheck.Status.FAIL : SchemaCheck.Status.WARN;
    }

    private static String shorten(String s) {
        if (s == null) return "";
        String one = s.replaceAll("\\s+", " ").trim();
        return one.length() > 220 ? one.substring(0, 217) + "..." : one;
    }

    private static Optional<Loaded> load(String key) {
        return CACHE.computeIfAbsent(key, k -> {
            String resource = "api-schemas/" + k + ".schema.json";
            try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(resource)) {
                if (in == null) return Optional.empty();
                JsonNode raw = MAPPER.readTree(in);
                JsonSchema schema = FACTORY.getSchema(raw);
                return Optional.of(new Loaded(resource, schema, SchemaRuleWalker.rulesOf(raw)));
            } catch (Exception e) {
                throw new IllegalStateException("API schema " + resource + " could not be loaded: " + e.getMessage(), e);
            }
        });
    }
}
