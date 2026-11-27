package com.gsl.reports;

import java.util.List;

/**
 * Domain-agnostic hierarchical Test Data node model for {@link TestDataTreeRenderer}.
 * Supports up to 3 nesting levels: Tab -> Section -> Table ({@code Field | Value | Source}).
 */
public final class TestDataNode {

    public enum DataSourceKind {
        EXCEL("Excel"),
        DB("DB"),
        API("API"),
        GENERATED("Generated"),
        DEFAULT("Default");

        private final String label;
        DataSourceKind(String label) { this.label = label; }
        public String label() { return label; }
    }

    public record DataRow(String field, String value, DataSourceKind source) {}

    private final String title;
    private final String summary;
    private final List<DataRow> rows;
    private final List<TestDataNode> children;
    private final boolean openByDefault;

    private TestDataNode(String title, String summary, List<DataRow> rows,
                         List<TestDataNode> children, boolean openByDefault) {
        this.title = title;
        this.summary = summary;
        this.rows = rows != null ? List.copyOf(rows) : List.of();
        this.children = children != null ? List.copyOf(children) : List.of();
        this.openByDefault = openByDefault;
    }

    public static TestDataNode leaf(String title, String summary, List<DataRow> rows, boolean openByDefault) {
        return new TestDataNode(title, summary, rows, List.of(), openByDefault);
    }

    public static TestDataNode group(String title, String summary, List<TestDataNode> children, boolean openByDefault) {
        return new TestDataNode(title, summary, List.of(), children, openByDefault);
    }

    public String title() { return title; }
    public String summary() { return summary; }
    public List<DataRow> rows() { return rows; }
    public List<TestDataNode> children() { return children; }
    public boolean isOpenByDefault() { return openByDefault; }
    public boolean isEmpty() { return rows.isEmpty() && children.isEmpty(); }
}
