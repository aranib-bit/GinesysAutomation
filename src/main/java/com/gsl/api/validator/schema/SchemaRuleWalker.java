package com.gsl.api.validator.schema;

import com.fasterxml.jackson.databind.JsonNode;
import com.gsl.validation.ApiValidationLevel.Severity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Lists, from a schema document, every verification it performs - so the report can show each one as PASS/FAIL, not just the failures.
 * Value sets that came from observation ({@code x-observedValues}) are DETAIL severity; everything else is CORE.
 */
final class SchemaRuleWalker {

    private SchemaRuleWalker() {}

    static List<SchemaRule> rulesOf(JsonNode root) {
        List<SchemaRule> out = new ArrayList<>();
        walk(root, "", "", out);
        return out;
    }

    private static void walk(JsonNode node, String path, String pointer, List<SchemaRule> out) {
        if (node == null || !node.isObject()) return;
        String where = path.isEmpty() ? "(root)" : path;

        JsonNode type = node.get("type");
        if (type != null) {
            out.add(new SchemaRule(where, SchemaRule.DATA_TYPE, "type " + typeText(type), Severity.CORE, null));
        }
        JsonNode props = node.get("properties");
        if (props != null && props.isObject()) {
            int required = node.has("required") ? node.get("required").size() : 0;
            out.add(new SchemaRule(where, SchemaRule.STRUCTURE,
                    "object with " + props.size() + " known field(s), " + required + " required (other fields allowed)", Severity.CORE, null));
            if (node.has("required")) {
                for (JsonNode r : node.get("required")) {
                    out.add(new SchemaRule(join(path, r.asText()), SchemaRule.REQUIRED, "field present (may be null if its type allows null)", Severity.CORE, null));
                }
            }
            Iterator<String> names = props.fieldNames();
            while (names.hasNext()) {
                String n = names.next();
                walk(props.get(n), join(path, n), pointer + "/properties/" + n, out);
            }
        }
        JsonNode items = node.get("items");
        if (items != null && items.isObject()) {
            out.add(new SchemaRule(where, SchemaRule.ARRAY, "every item matches the item schema"
                    + (node.has("minItems") ? ", at least " + node.get("minItems").asInt() + " item(s)" : ""), Severity.CORE, null));
            walk(items, path + "[]", pointer + "/items", out);
        } else if (node.has("minItems")) {
            out.add(new SchemaRule(where, SchemaRule.ARRAY, "at least " + node.get("minItems").asInt() + " item(s)", Severity.CORE, null));
        }
        JsonNode en = node.get("enum");
        if (en != null && en.isArray()) {
            Severity sev = node.has("x-observedValues") ? Severity.DETAIL : Severity.CORE;
            out.add(new SchemaRule(where, SchemaRule.ENUM, "one of " + en + (sev == Severity.DETAIL ? " (observed set, not specified)" : ""), sev, null));
        }
        JsonNode all = node.get("allOf");
        if (all != null && all.isArray()) {
            for (int i = 0; i < all.size(); i++) {
                JsonNode part = all.get(i);
                String ptr = pointer + "/allOf/" + i;
                if (part.has("x-rule")) {
                    out.add(new SchemaRule(where, SchemaRule.CONDITIONAL, part.get("x-rule").asText(), Severity.CORE, ptr));
                }
                // an allOf part without a condition (e.g. a plain property constraint) is walked like any other node
                if (!part.has("if")) walk(part, path, ptr, out);
            }
        }
    }

    private static String typeText(JsonNode type) {
        if (!type.isArray()) return type.asText();
        List<String> t = new ArrayList<>();
        type.forEach(x -> t.add(x.asText()));
        return String.join(" or ", t);
    }

    private static String join(String path, String name) {
        return path.isEmpty() ? name : path + "." + name;
    }
}
