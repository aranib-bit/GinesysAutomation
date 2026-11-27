package com.gsl.utils.list;

import java.util.ArrayList;
import java.util.List;

/**
 * Generic description of a list query — filter criteria (all ANDed, as grid column filters are in
 * the Finance list API), sort keys in priority order, and a page window. Property names are the
 * list DTO property names (e.g. {@code VoucherNumber}); translating them to a data source (SQL
 * column, in-memory row key) is the consumer's job, so this class has no Selenium/DB/domain types.
 */
public final class ListQuerySpec {

    /** {@code op} is a {@link ListOperator} (which owns its SQL and value pattern). */
    public record Criterion(String property, ListOperator op, String value) {
        @Override
        public String toString() {
            return property + " " + op + " \"" + value + "\"";
        }
    }

    public record SortKey(String property, boolean ascending) {
        @Override
        public String toString() {
            return property + (ascending ? " ASC" : " DESC");
        }
    }

    private final List<Criterion> criteria = new ArrayList<>();
    private final List<SortKey> sort = new ArrayList<>();

    public static ListQuerySpec create() {
        return new ListQuerySpec();
    }

    public ListQuerySpec where(String property, ListOperator op, String value) {
        criteria.add(new Criterion(property, op, value));
        return this;
    }

    /** The criterion a {@link ColumnOperation} stands for — the same operation the UI is asked to perform, as expected-data logic. */
    public ListQuerySpec where(String property, ColumnOperation operation) {
        if (operation instanceof ColumnOperation.Text t) {
            return where(property, t.mode() == ColumnOperation.TextMode.EXACT ? ListOperator.EQUALS : ListOperator.CONTAINS, t.value());
        }
        if (operation instanceof ColumnOperation.Date d) {
            ListOperator op = switch (d.op()) {
                case AFTER -> ListOperator.AFTER;
                case BEFORE -> ListOperator.BEFORE;
                case ON -> ListOperator.ON;
            };
            return where(property, op, d.date().toString());
        }
        if (operation instanceof ColumnOperation.Number n) {
            ListOperator op = switch (n.op()) {
                case GREATER_THAN -> ListOperator.GREATER_THAN;
                case LESS_THAN -> ListOperator.LESS_THAN;
                case EQUALS -> ListOperator.NUMBER_EQUALS;
            };
            return where(property, op, n.value().toPlainString());
        }
        ColumnOperation.Choice c = (ColumnOperation.Choice) operation;
        return where(property, ListOperator.IN, String.join(ListOperator.IN_SEPARATOR, c.dbValues()));
    }

    public ListQuerySpec orderBy(String property, boolean ascending) {
        sort.add(new SortKey(property, ascending));
        return this;
    }

    public List<Criterion> criteria() {
        return List.copyOf(criteria);
    }

    public List<SortKey> sort() {
        return List.copyOf(sort);
    }

    public String describe() {
        String where = criteria.isEmpty() ? "(none)" : criteria.toString();
        String order = sort.isEmpty() ? "(none)" : sort.toString();
        return "filter=" + where + "; sort=" + order;
    }
}
