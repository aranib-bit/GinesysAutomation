package com.gsl.api.validator.schema;

import com.gsl.validation.ApiValidationLevel.Severity;

/**
 * One verification a schema performs, written so a report reader can see what is checked: where ({@code path}), what kind of check
 * ({@code checkType}: Structure, Data type, Required, Enum, Array shape, Conditional), what is expected, and how important it is.
 * {@code pointer} is set only for conditional rules: the schema location whose evaluation path identifies a violation of this rule.
 */
public record SchemaRule(String path, String checkType, String expected, Severity severity, String pointer) {

    public static final String STRUCTURE = "Structure";
    public static final String DATA_TYPE = "Data type";
    public static final String REQUIRED = "Required";
    public static final String ENUM = "Enum / value set";
    public static final String ARRAY = "Array shape";
    public static final String CONDITIONAL = "Conditional";
    public static final String CONSTRAINT = "Constraint";

    public String key() {
        // several conditional rules can share one path, so their schema pointer keeps them apart
        return path + "\u0000" + checkType + (pointer == null ? "" : "\u0000" + pointer);
    }
}
