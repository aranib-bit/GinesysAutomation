package com.gsl.rules.edit;

import java.util.Map;

/**
 * The SQL form of a rule: a fragment to AND into a candidate query, with its bind parameters. Fragments use the alias {@code m} for the
 * document header table, as the existing claim queries do. The Java form ({@link EditRule#evaluate}) and this form come from the same rule
 * object so they cannot drift apart.
 */
public record SqlCriteria(String fragment, Map<String, Object> binds) {

    public static SqlCriteria of(String fragment) {
        return new SqlCriteria(fragment, Map.of());
    }
}
