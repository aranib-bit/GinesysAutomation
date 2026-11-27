package com.gsl.execution.metadata;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.enums.ApiPlatform;
import com.gsl.enums.AppFeature;
import com.gsl.enums.AppOperation;
import com.gsl.enums.ExecutionSpeed;
import com.gsl.enums.ListCheck;
import com.gsl.enums.TestScope;
import com.gsl.enums.TestType;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;

import java.util.EnumSet;
import java.util.Set;

/**
 * Normalised selection metadata of one test method. Method-level annotation is authoritative (no
 * class-level merging). The single {@code operation()} and the {@code operations()} array are unioned,
 * {@code NONE} dropped, so an operation-less method simply has an empty set.
 *
 * <p>{@code type}, {@code platform} and {@code speeds} are the surface/speed dimensions. {@code speeds} holds only what
 * the method declared; the default for an empty set depends on the type and is applied by
 * {@link #effectiveSpeeds()}.
 */
public record TestMethodMetadata(
        String name,
        boolean annotated,
        MainModuleType module,
        String subModule,
        Set<AppOperation> operations,
        Set<AppFeature> features,
        Set<TestScope> scopes,
        Set<ListCheck> listChecks,
        TestType type,
        ApiPlatform platform,
        Set<ExecutionSpeed> speeds) {

    public TestMethodMetadata {
        operations = Set.copyOf(operations);
        features = Set.copyOf(features);
        scopes = Set.copyOf(scopes);
        listChecks = Set.copyOf(listChecks);
        speeds = Set.copyOf(speeds);
    }

    /** Metadata of a UI ({@link TestType#WEB}) method with no declared speed — the shape every test had before type/speed existed. */
    public TestMethodMetadata(String name, boolean annotated, MainModuleType module, String subModule,
                              Set<AppOperation> operations, Set<AppFeature> features,
                              Set<TestScope> scopes, Set<ListCheck> listChecks) {
        this(name, annotated, module, subModule, operations, features, scopes, listChecks,
                TestType.WEB, ApiPlatform.WEBAPI, Set.of());
    }

    /** Metadata for a method with no {@code @FrameworkAnnotation}. */
    public static TestMethodMetadata unannotated(String name) {
        return new TestMethodMetadata(name, false, null, null, Set.of(), Set.of(), Set.of(), Set.of());
    }

    /** Metadata read from the annotation; {@code ann == null} yields {@link #unannotated(String)}. */
    public static TestMethodMetadata of(String name, FrameworkAnnotation ann) {
        if (ann == null) {
            return unannotated(name);
        }
        EnumSet<AppOperation> ops = EnumSet.noneOf(AppOperation.class);
        ops.add(ann.operation());
        ops.addAll(java.util.Arrays.asList(ann.operations()));
        ops.remove(AppOperation.NONE);
        EnumSet<AppFeature> features = EnumSet.noneOf(AppFeature.class);
        features.addAll(java.util.Arrays.asList(ann.features()));
        EnumSet<TestScope> scopes = EnumSet.noneOf(TestScope.class);
        scopes.addAll(java.util.Arrays.asList(ann.scopes()));
        EnumSet<ListCheck> checks = EnumSet.noneOf(ListCheck.class);
        checks.addAll(java.util.Arrays.asList(ann.listChecks()));
        EnumSet<ExecutionSpeed> speeds = EnumSet.noneOf(ExecutionSpeed.class);
        speeds.addAll(java.util.Arrays.asList(ann.speeds()));
        return new TestMethodMetadata(name, true, ann.module(), ann.subModule(), ops, features, scopes, checks,
                ann.type(), ann.platform(), speeds);
    }

    /**
     * The speeds this method takes part in. Declared speeds win; otherwise an {@link TestType#API} method runs in FAST
     * only (SLOW is the full UI suite) and every other type runs in both.
     */
    public Set<ExecutionSpeed> effectiveSpeeds() {
        if (!speeds.isEmpty()) {
            return speeds;
        }
        return type == TestType.API ? EnumSet.of(ExecutionSpeed.FAST) : EnumSet.allOf(ExecutionSpeed.class);
    }
}
