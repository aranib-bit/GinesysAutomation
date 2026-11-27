package com.gsl.execution.selection;

import com.gsl.execution.config.TestExecutionConfig;
import com.gsl.execution.metadata.TestMethodMetadata;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Selection outcome for one TestNG {@code <test>}: which methods were selected and, for the rest, why not. */
public final class TestSelectionResult {

    private final String testName;
    private final List<String> selected = new ArrayList<>();
    private final Map<String, TestExclusionReason> excluded = new LinkedHashMap<>();

    public TestSelectionResult(String testName) {
        this.testName = testName;
    }

    /** Evaluates every method against {@code cfg} and collects the outcome (order preserved). */
    public static TestSelectionResult evaluate(String testName, TestExecutionConfig cfg,
                                               List<TestMethodMetadata> methods, TestSelectionEngine engine) {
        TestSelectionResult r = new TestSelectionResult(testName);
        for (TestMethodMetadata m : methods) {
            TestSelectionEngine.Decision d = engine.evaluate(cfg, m);
            if (d.selected()) {
                r.selected.add(m.name());
            } else {
                r.excluded.put(m.name(), d.reason());
            }
        }
        return r;
    }

    public String testName()                           { return testName; }
    public List<String> selected()                     { return List.copyOf(selected); }
    /** Excluded methods with their reason, in original order. */
    public Map<String, TestExclusionReason> excluded() { return java.util.Collections.unmodifiableMap(excluded); }
    public int total()                                 { return selected.size() + excluded.size(); }
    public boolean isEmpty()                           { return selected.isEmpty(); }

    /** Number of excluded methods per reason (only reasons that occurred). */
    public Map<TestExclusionReason, Integer> excludedByReason() {
        Map<TestExclusionReason, Integer> counts = new EnumMap<>(TestExclusionReason.class);
        excluded.values().forEach(r -> counts.merge(r, 1, Integer::sum));
        return counts;
    }
}
