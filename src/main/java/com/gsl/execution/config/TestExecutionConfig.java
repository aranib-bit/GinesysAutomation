package com.gsl.execution.config;

import com.gsl.enums.ApiPlatform;
import com.gsl.enums.AppFeature;
import com.gsl.enums.AppOperation;
import com.gsl.enums.ExecutionSpeed;
import com.gsl.enums.ListCheck;
import com.gsl.enums.TestScope;
import com.gsl.enums.TestType;

import java.util.Set;

/**
 * Immutable description of what a run was asked to execute. An empty set / null string means "no
 * restriction" for that dimension (the {@code ALL} value). Built by {@link TestExecutionConfigFactory}
 * from the {@code fw.*} and {@code exec.speed} system properties, identically for Jenkins, local Maven and IDE runs.
 *
 * @param types              surfaces to run ({@code -Dfw.type}); empty = all
 * @param apiPlatforms       API platforms to run, for {@link TestType#API} methods only ({@code -Dfw.apiPlatform}); empty = all
 * @param speed              {@code -Dexec.speed}; {@code null} = no speed filter, the run behaves as it did before the option existed
 * @param includeUnannotated when true, methods without a {@code @FrameworkAnnotation} stay eligible even
 *                           under operation/feature/scope/listCheck/type filters (escape hatch, {@code -Dfw.unannotated=include})
 * @param dryRun             report the selection but run nothing ({@code -Dfw.selection.dryRun=true})
 */
public record TestExecutionConfig(
        Set<AppOperation> operations,
        Set<AppFeature> features,
        Set<TestScope> scopes,
        Set<ListCheck> listChecks,
        String module,
        String subModule,
        String group,
        boolean includeUnannotated,
        boolean dryRun,
        Set<TestType> types,
        Set<ApiPlatform> apiPlatforms,
        ExecutionSpeed speed) {

    public TestExecutionConfig {
        operations = Set.copyOf(operations);
        features = Set.copyOf(features);
        scopes = Set.copyOf(scopes);
        listChecks = Set.copyOf(listChecks);
        types = Set.copyOf(types);
        apiPlatforms = Set.copyOf(apiPlatforms);
    }

    /** A config with no type, platform or speed restriction — the shape every config had before those dimensions existed. */
    public TestExecutionConfig(Set<AppOperation> operations, Set<AppFeature> features, Set<TestScope> scopes,
                               Set<ListCheck> listChecks, String module, String subModule, String group,
                               boolean includeUnannotated, boolean dryRun) {
        this(operations, features, scopes, listChecks, module, subModule, group, includeUnannotated, dryRun,
                Set.of(), Set.of(), null);
    }

    /** True when no selection filter is set — the run must behave exactly as it did before filtering existed. */
    public boolean isUnfiltered() {
        return !hasAttributeFilter() && module == null && subModule == null && group == null && speed == null;
    }

    /**
     * True when an operation/feature/scope/listCheck/type/platform filter is set (the dimensions that require explicit
     * metadata). The speed filter is deliberately not one of them: a method with no annotation is not an API test, so
     * a speed never needs to exclude it.
     */
    public boolean hasAttributeFilter() {
        return !operations.isEmpty() || !features.isEmpty() || !scopes.isEmpty() || !listChecks.isEmpty()
                || !types.isEmpty() || !apiPlatforms.isEmpty();
    }
}
