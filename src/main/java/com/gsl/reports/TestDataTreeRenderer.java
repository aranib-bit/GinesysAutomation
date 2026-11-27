package com.gsl.reports;

import com.gsl.utils.SensitiveDataMasker;

import java.util.List;

/**
 * Generic HTML renderer for hierarchical {@link TestDataNode} trees using {@link FoldableSectionRenderer}.
 * Enforces {@code TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md} Part 2 rules:
 * zero domain imports, {@code Field | Value | Source} columns, no null/empty rows, and foldable tabs.
 */
public final class TestDataTreeRenderer {

    private static final String[] COL_WIDTHS = {"34%", "48%", "18%"};

    private TestDataTreeRenderer() {}

    public static String renderHtml(String containerTitle, List<TestDataNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(FoldableSectionRenderer.CSS);
        sb.append("<div class='rs-wrap'>");
        sb.append(FoldableSectionRenderer.sectionOpen(
                "open",
                "rs-top rs-ui",
                "",
                FoldableSectionRenderer.headerLabel("", containerTitle, 0)));

        for (TestDataNode node : nodes) {
            if (node != null && !node.isEmpty()) {
                renderNode(sb, node, 1);
            }
        }

        sb.append(FoldableSectionRenderer.sectionClose());
        sb.append("</div>");
        return sb.toString();
    }

    private static void renderNode(StringBuilder sb, TestDataNode node, int depth) {
        if (depth > 3) {
            return;
        }
        String openAttr = node.isOpenByDefault() ? "open" : "";
        String label = node.summary() != null && !node.summary().isBlank()
                ? escapeHtml(node.title()) + " <span style='font-weight:400;opacity:0.75'>(" + escapeHtml(node.summary()) + ")</span>"
                : escapeHtml(node.title());

        sb.append("<details class='rs-inner' ").append(openAttr).append(">");
        sb.append("<summary class='rs-sub'><span>").append(label).append("</span><span class='rs-chev'>&#9650;</span></summary>");

        if (!node.rows().isEmpty()) {
            renderRowsTable(sb, node.rows());
        }
        for (TestDataNode child : node.children()) {
            if (child != null && !child.isEmpty()) {
                renderNode(sb, child, depth + 1);
            }
        }
        sb.append("</details>");
    }

    private static void renderRowsTable(StringBuilder sb, List<TestDataNode.DataRow> rows) {
        sb.append("<table class='rs-tbl' style='font-size:12px;'>");
        sb.append("<thead><tr style='background:#F1F5F9;text-align:left;color:#475569;font-size:11px;'>");
        sb.append("<th style='width:").append(COL_WIDTHS[0]).append(";padding:5px 12px;border-bottom:1px solid #E2E8F0;'>Field</th>");
        sb.append("<th style='width:").append(COL_WIDTHS[1]).append(";padding:5px 12px;border-bottom:1px solid #E2E8F0;'>Value</th>");
        sb.append("<th style='width:").append(COL_WIDTHS[2]).append(";padding:5px 12px;border-bottom:1px solid #E2E8F0;'>Source</th>");
        sb.append("</tr></thead><tbody>");

        for (TestDataNode.DataRow r : rows) {
            if (r.value() == null || r.value().isBlank()) {
                continue;
            }
            String safeVal = SensitiveDataMasker.isSensitiveByName(r.field())
                    ? SensitiveDataMasker.mask(r.value())
                    : r.value();
            String srcLabel = r.source() != null ? r.source().label() : "DB";
            sb.append("<tr>");
            sb.append("<td style='padding:5px 12px;border-bottom:1px solid #F1F5F9;color:#334155;'>").append(escapeHtml(r.field())).append("</td>");
            sb.append("<td style='padding:5px 12px;border-bottom:1px solid #F1F5F9;color:#0F172A;font-weight:500;'>").append(escapeHtml(safeVal)).append("</td>");
            sb.append("<td style='padding:5px 12px;border-bottom:1px solid #F1F5F9;color:#64748B;font-size:11px;'>").append(escapeHtml(srcLabel)).append("</td>");
            sb.append("</tr>");
        }
        sb.append("</tbody></table>");
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
