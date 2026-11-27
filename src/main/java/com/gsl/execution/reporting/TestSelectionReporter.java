package com.gsl.execution.reporting;

import com.gsl.execution.config.TestExecutionConfig;
import com.gsl.execution.selection.TestSelectionResult;

import java.util.Collection;
import java.util.stream.Collectors;

/** Human-readable selection summary for the log (and dry-run output). */
public final class TestSelectionReporter {

    private TestSelectionReporter() {}

    public static String format(TestExecutionConfig cfg, TestSelectionResult r) {
        StringBuilder sb = new StringBuilder("\n====================================================\n");
        sb.append("             TEST EXECUTION SELECTION\n");
        sb.append("====================================================\n");
        sb.append("Test (TestNG)     : ").append(r.testName()).append('\n');
        sb.append("Operation         : ").append(names(cfg.operations())).append('\n');
        sb.append("Feature           : ").append(names(cfg.features())).append('\n');
        sb.append("Scope             : ").append(names(cfg.scopes())).append('\n');
        sb.append("List check        : ").append(names(cfg.listChecks())).append('\n');
        sb.append("Type / API platform: ").append(names(cfg.types())).append(" / ").append(names(cfg.apiPlatforms())).append('\n');
        sb.append("Speed             : ").append(cfg.speed() == null ? "not set (no speed filter)" : cfg.speed().name()).append('\n');
        sb.append("Module / SubModule: ").append(orAll(cfg.module())).append(" / ").append(orAll(cfg.subModule())).append('\n');
        sb.append("Group             : ").append(orAll(cfg.group())).append('\n');
        sb.append("Unannotated       : ").append(cfg.includeUnannotated() ? "include" : "legacy rule").append('\n');
        sb.append("Total / Selected / Excluded : ").append(r.total()).append(" / ")
                .append(r.selected().size()).append(" / ").append(r.excluded().size()).append('\n');
        if (!r.excluded().isEmpty()) {
            sb.append("Exclusion details:\n");
            r.excludedByReason().forEach((reason, n) -> sb.append("  ").append(reason).append(" : ").append(n).append('\n'));
        }
        if (cfg.dryRun()) {
            sb.append("DRY RUN - selected methods:\n");
            r.selected().forEach(s -> sb.append("  ").append(s).append('\n'));
            r.excluded().forEach((s, reason) -> sb.append("  (excluded) ").append(s).append(" - ").append(reason).append('\n'));
            sb.append("No test executed.\n");
        }
        return sb.append("====================================================").toString();
    }

    private static String names(Collection<? extends Enum<?>> values) {
        return values.isEmpty() ? "ALL" : values.stream().map(Enum::name).sorted().collect(Collectors.joining(","));
    }

    private static String orAll(String v) {
        return v == null ? "ALL" : v;
    }
}
