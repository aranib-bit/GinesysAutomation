package com.gsl.execution.reporting;

import com.gsl.execution.config.TestExecutionConfig;
import com.gsl.execution.selection.TestSelectionResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.stream.Collectors;

/**
 * Writes the machine-readable selection manifest ({@code <project>/target/execution/selection-<test>.json})
 * that Jenkins reads to detect "zero methods selected" without parsing console text.
 * {@code status} is {@code NO_TESTS_SELECTED}, {@code DRY_RUN} or {@code SELECTED}.
 */
public final class ExecutionManifestWriter {

    private ExecutionManifestWriter() {}

    public static String status(TestExecutionConfig cfg, TestSelectionResult r) {
        if (cfg.dryRun()) return "DRY_RUN";
        return r.isEmpty() ? "NO_TESTS_SELECTED" : "SELECTED";
    }

    public static String toJson(TestExecutionConfig cfg, TestSelectionResult r) {
        StringBuilder sb = new StringBuilder("{\n");
        sb.append("  \"test\": ").append(q(r.testName())).append(",\n");
        sb.append("  \"status\": ").append(q(status(cfg, r))).append(",\n");
        sb.append("  \"filters\": {\n");
        sb.append("    \"operations\": ").append(arr(cfg.operations())).append(",\n");
        sb.append("    \"features\": ").append(arr(cfg.features())).append(",\n");
        sb.append("    \"scopes\": ").append(arr(cfg.scopes())).append(",\n");
        sb.append("    \"listChecks\": ").append(arr(cfg.listChecks())).append(",\n");
        sb.append("    \"types\": ").append(arr(cfg.types())).append(",\n");
        sb.append("    \"apiPlatforms\": ").append(arr(cfg.apiPlatforms())).append(",\n");
        sb.append("    \"speed\": ").append(cfg.speed() == null ? "null" : q(cfg.speed().name())).append(",\n");
        sb.append("    \"module\": ").append(cfg.module() == null ? "null" : q(cfg.module())).append(",\n");
        sb.append("    \"subModule\": ").append(cfg.subModule() == null ? "null" : q(cfg.subModule())).append(",\n");
        sb.append("    \"group\": ").append(cfg.group() == null ? "null" : q(cfg.group())).append("\n  },\n");
        sb.append("  \"selection\": { \"total\": ").append(r.total()).append(", \"selected\": ").append(r.selected().size())
                .append(", \"excluded\": ").append(r.excluded().size()).append(" },\n");
        sb.append("  \"excludedByReason\": {")
                .append(r.excludedByReason().entrySet().stream()
                        .map(e -> q(e.getKey().name()) + ": " + e.getValue()).collect(Collectors.joining(", ")))
                .append("},\n");
        sb.append("  \"selectedMethods\": [")
                .append(r.selected().stream().map(ExecutionManifestWriter::q).collect(Collectors.joining(", ")))
                .append("]\n}\n");
        return sb.toString();
    }

    /** Writes the manifest; failure to write is reported to the caller, never swallowed silently. */
    public static Path write(Path dir, TestExecutionConfig cfg, TestSelectionResult r) throws IOException {
        Files.createDirectories(dir);
        Path file = dir.resolve("selection-" + r.testName().replaceAll("[^A-Za-z0-9._-]", "_") + ".json");
        Files.writeString(file, toJson(cfg, r), StandardCharsets.UTF_8);
        return file;
    }

    private static String arr(Collection<? extends Enum<?>> v) {
        return "[" + v.stream().map(Enum::name).sorted().map(ExecutionManifestWriter::q).collect(Collectors.joining(", ")) + "]";
    }

    private static String q(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
