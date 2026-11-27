package com.gsl.api.validator.schema;

import java.util.List;

/**
 * Everything checked for one API call side: {@code call} is the numbered label ("#3 GET /Finance/api/sites"), {@code side} is Request or
 * Response, {@code schemaFile} the schema used (null when the call has none), {@code checks} one row per rule.
 */
public record SchemaCallResult(String call, String side, String schemaFile, String note, List<SchemaCheck> checks) {

    public boolean covered() {
        return schemaFile != null;
    }

    public long count(SchemaCheck.Status s) {
        return checks.stream().filter(c -> c.status() == s).count();
    }
}
