package com.gsl.execution.selection;

import com.gsl.enums.SubModuleResolver;
import com.gsl.enums.TestType;
import com.gsl.execution.config.TestExecutionConfig;
import com.gsl.execution.metadata.TestMethodMetadata;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;

import java.util.Collections;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * Decides whether one method is eligible for a run. Pure logic — no TestNG, no system properties — so it is
 * fully unit-testable and identical for Jenkins, Maven and IDE runs.
 *
 * <p>Contract: OR within a dimension, AND across dimensions; an empty dimension is unrestricted; a selected
 * dimension needs explicit matching metadata. With no filter at all every method is selected (today's behaviour).
 * Unannotated methods: always eligible under the legacy module/subModule/group filters, excluded under
 * operation/feature/scope/listCheck filters unless {@link TestExecutionConfig#includeUnannotated()}.
 */
public final class TestSelectionEngine {

    /** Resolves a module + sub-module code to its {@code fw.group}; throws IllegalArgumentException when unknown. */
    private final BiFunction<MainModuleType, String, String> groupResolver;

    public TestSelectionEngine() {
        this((module, sub) -> SubModuleResolver.resolve(module, sub).getGroup());
    }

    public TestSelectionEngine(BiFunction<MainModuleType, String, String> groupResolver) {
        this.groupResolver = groupResolver;
    }

    /** Outcome for one method: selected, or the first reason it was excluded. */
    public record Decision(boolean selected, TestExclusionReason reason) {
        static final Decision SELECTED = new Decision(true, null);
        static Decision excluded(TestExclusionReason r) { return new Decision(false, r); }
    }

    /**
     * True for an API test that nothing asked for: a run with no {@code exec.speed} and no {@code fw.type} must behave exactly
     * as it did before API tests existed, so an API test only takes part when the run names FAST (or any speed that includes
     * it) or lists API in {@code fw.type}.
     */
    public static boolean isUnrequestedApi(TestExecutionConfig cfg, TestMethodMetadata m) {
        return m.annotated() && m.type() == TestType.API && cfg.speed() == null
                && !cfg.types().contains(TestType.API) && cfg.apiPlatforms().isEmpty();
    }

    public Decision evaluate(TestExecutionConfig cfg, TestMethodMetadata m) {
        if (isUnrequestedApi(cfg, m)) {
            return Decision.excluded(TestExclusionReason.API_NOT_REQUESTED);
        }
        if (cfg.isUnfiltered()) {
            return Decision.SELECTED;
        }
        if (!m.annotated()) {
            return (cfg.hasAttributeFilter() && !cfg.includeUnannotated())
                    ? Decision.excluded(TestExclusionReason.UNANNOTATED)
                    : Decision.SELECTED;
        }
        if (cfg.module() != null && !m.module().name().equals(cfg.module())) {
            return Decision.excluded(TestExclusionReason.MODULE_MISMATCH);
        }
        if (cfg.subModule() != null && !m.subModule().equals(cfg.subModule())) {
            return Decision.excluded(TestExclusionReason.SUBMODULE_MISMATCH);
        }
        if (!matches(cfg.operations(), m.operations())) {
            return Decision.excluded(TestExclusionReason.OPERATION_MISMATCH);
        }
        if (!matches(cfg.features(), m.features())) {
            return Decision.excluded(TestExclusionReason.FEATURE_MISMATCH);
        }
        if (!matches(cfg.scopes(), m.scopes())) {
            return Decision.excluded(TestExclusionReason.SCOPE_MISMATCH);
        }
        if (!matches(cfg.listChecks(), m.listChecks())) {
            return Decision.excluded(TestExclusionReason.LIST_CHECK_MISMATCH);
        }
        if (cfg.group() != null) {
            try {
                if (!cfg.group().equals(groupResolver.apply(m.module(), m.subModule()))) {
                    return Decision.excluded(TestExclusionReason.GROUP_MISMATCH);
                }
            } catch (IllegalArgumentException e) {
                return Decision.excluded(TestExclusionReason.GROUP_UNRESOLVABLE);
            }
        }
        if (!cfg.types().isEmpty() && !cfg.types().contains(m.type())) {
            return Decision.excluded(TestExclusionReason.TYPE_MISMATCH);
        }
        // The API platform only means something for an API test; a web or mobile method is never excluded by it.
        if (m.type() == TestType.API && !cfg.apiPlatforms().isEmpty() && !cfg.apiPlatforms().contains(m.platform())) {
            return Decision.excluded(TestExclusionReason.PLATFORM_MISMATCH);
        }
        if (cfg.speed() != null && !m.effectiveSpeeds().contains(cfg.speed())) {
            return Decision.excluded(TestExclusionReason.SPEED_MISMATCH);
        }
        return Decision.SELECTED;
    }

    /** Empty requested set = unrestricted; otherwise the method must declare at least one requested value. */
    private static <E> boolean matches(Set<E> requested, Set<E> declared) {
        return requested.isEmpty() || !Collections.disjoint(requested, declared);
    }
}
