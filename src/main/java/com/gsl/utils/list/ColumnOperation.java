package com.gsl.utils.list;



import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * What a caller wants done to one list column: a text filter, a date filter, a number filter or a checkbox-list
 * selection. Immutable and UI-free — {@link com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter.ListColumnOperations} performs it, and {@link #describe()} names it in
 * reports and failure messages.
 */
public sealed interface ColumnOperation {

    enum TextMode { CONTAINS, EXACT }

    /** After / Before / On, as the date flyout offers them. */
    enum DateOp { AFTER, BEFORE, ON }

    enum NumberOp { GREATER_THAN, LESS_THAN, EQUALS }

    /** Free-text filter ("Contains anywhere..." / "Exact match..."). */
    record Text(TextMode mode, String value) implements ColumnOperation { }

    record Date(DateOp op, LocalDate date) implements ColumnOperation { }

    record Number(NumberOp op, BigDecimal value) implements ColumnOperation { }

    /** Checkbox-list filter: exactly these labels end up ticked (others are unticked). {@code dbValues} are the list-view values. */
    record Choice(List<String> labels, List<String> dbValues) implements ColumnOperation { }

    static ColumnOperation text(TextMode mode, String value) {
        return new Text(mode, value);
    }

    static ColumnOperation contains(String value) {
        return new Text(TextMode.CONTAINS, value);
    }

    static ColumnOperation exact(String value) {
        return new Text(TextMode.EXACT, value);
    }

    static ColumnOperation date(DateOp op, LocalDate date) {
        return new Date(op, date);
    }

    static ColumnOperation number(NumberOp op, BigDecimal value) {
        return new Number(op, value);
    }

    static ColumnOperation choice(FilterChoice... choices) {
        return new Choice(Arrays.stream(choices).map(FilterChoice::screenLabel).toList(),
                Arrays.stream(choices).map(FilterChoice::dbValue).toList());
    }

    /** Escape hatch: choices by plain label (the list-view value is taken to be the label). */
    static ColumnOperation choiceLabels(String... labels) {
        return new Choice(List.of(labels), List.of(labels));
    }

    /** One-line description for reports and failure messages. */
    default String describe() {
        if (this instanceof Text t) {
            return "text " + t.mode() + " \"" + t.value() + "\"";
        }
        if (this instanceof Date d) {
            return "date " + d.op() + " " + d.date();
        }
        if (this instanceof Number n) {
            return "number " + n.op() + " " + n.value();
        }
        return "choice " + ((Choice) this).labels();
    }
}
