package com.gsl.utils.list;

/**
 * The filter operators a list query understands — the ONE place each operator's meaning is defined: the SQL
 * predicate template ({@code {col}} = the column, {@code {p}} = the bind parameter) and the pattern the bound
 * value takes ({@code {v}} = the raw value; LIKE wildcards in it are escaped when {@code escapeLike}).
 * Callers name an operator, never write its SQL or its value pattern.
 */
public enum ListOperator {

    CONTAINS("v.{col}::text ILIKE {p}", "%{v}%", true),
    STARTS_WITH("v.{col}::text ILIKE {p}", "{v}%", true),
    EQUALS("lower(v.{col}::text) = lower({p})", "{v}", false),
    GTE("v.{col} >= {p}::timestamp", "{v}", false),
    LTE("v.{col} <= {p}::timestamp", "{v}", false),

    /** Date filters compare the calendar day only (the grid's date picker has no time). */
    AFTER("v.{col}::date > {p}::date", "{v}", false),
    BEFORE("v.{col}::date < {p}::date", "{v}", false),
    ON("v.{col}::date = {p}::date", "{v}", false),

    GREATER_THAN("v.{col} > {p}::numeric", "{v}", false),
    LESS_THAN("v.{col} < {p}::numeric", "{v}", false),
    NUMBER_EQUALS("v.{col} = {p}::numeric", "{v}", false),

    /** Checkbox-list filters: the bound value is the choices joined by {@link #IN_SEPARATOR}. */
    IN("lower(v.{col}::text) = ANY(string_to_array(lower({p}), E'\\x1f'))", "{v}", false);

    /** Separator (ASCII unit separator) between the values of an {@link #IN} criterion. */
    public static final String IN_SEPARATOR = "\u001f";

    private final String sqlTemplate;
    private final String valuePattern;
    private final boolean escapeLike;

    ListOperator(String sqlTemplate, String valuePattern, boolean escapeLike) {
        this.sqlTemplate = sqlTemplate;
        this.valuePattern = valuePattern;
        this.escapeLike = escapeLike;
    }

    /** The predicate on {@code column}, binding {@code :bindName}. */
    public String predicate(String column, String bindName) {
        return sqlTemplate.replace("{col}", column).replace("{p}", ":" + bindName);
    }

    /** The value to bind for the raw filter value. */
    public String bindValue(String rawValue) {
        String v = escapeLike ? rawValue.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") : rawValue;
        return valuePattern.replace("{v}", v);
    }
}
