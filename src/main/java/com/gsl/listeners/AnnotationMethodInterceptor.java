package com.gsl.listeners;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.execution.config.TestExecutionConfig;
import com.gsl.execution.config.TestExecutionConfigFactory;
import com.gsl.execution.metadata.TestMethodMetadata;
import com.gsl.execution.reporting.ExecutionManifestWriter;
import com.gsl.execution.reporting.TestSelectionReporter;
import com.gsl.execution.selection.TestSelectionEngine;
import com.gsl.execution.selection.TestSelectionResult;
import com.gsl.utils.Log;
import org.testng.IMethodInstance;
import org.testng.IMethodInterceptor;
import org.testng.ITestContext;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin TestNG adapter: reads the {@code fw.*} properties into a {@link TestExecutionConfig}, extracts each
 * method's {@link TestMethodMetadata}, and lets {@link TestSelectionEngine} decide. All rules live in the engine.
 *
 * Properties (all optional, compose freely; comma lists and ALL accepted for the enum dimensions):
 *   -Dfw.module  -Dfw.subModule  -Dfw.group
 *   -Dfw.operation=ADD,MODIFY   -Dfw.feature=LIST_VIEW   -Dfw.scope=SANITY   -Dfw.listCheck=PAGING
 *   -Dfw.unannotated=include    -Dfw.selection.dryRun=true
 *
 * With no property set the method list is returned untouched. A summary is logged and a manifest written to
 * {@code target/execution/} whenever a filter (or dry run) is active.
 */
public class AnnotationMethodInterceptor implements IMethodInterceptor {

    private final TestSelectionEngine engine = new TestSelectionEngine();

    /**
     * @return {@code methods} unchanged when nothing is filtered, the selected subset otherwise, or an
     *         empty list for a dry run
     * @throws IllegalArgumentException when a {@code fw.*} value is invalid (fails before any test runs)
     */
    @Override
    public List<IMethodInstance> intercept(List<IMethodInstance> methods, ITestContext context) {
        TestExecutionConfig cfg = TestExecutionConfigFactory.fromSystemProperties();
        // No filter means run everything, except an API test nobody asked for (see TestSelectionEngine#isUnrequestedApi): the
        // untouched list is returned only when it holds no such test, so every existing suite behaves exactly as before.
        if (cfg.isUnfiltered() && !cfg.dryRun() && methods.stream().noneMatch(m -> TestSelectionEngine.isUnrequestedApi(cfg,
                TestMethodMetadata.of(m.getMethod().getMethodName(),
                        m.getMethod().getConstructorOrMethod().getMethod().getAnnotation(FrameworkAnnotation.class))))) {
            return methods;   // no filter — run everything
        }

        List<TestMethodMetadata> metadata = new ArrayList<>();
        for (IMethodInstance m : methods) {
            java.lang.reflect.Method method = m.getMethod().getConstructorOrMethod().getMethod();
            metadata.add(TestMethodMetadata.of(
                    method.getDeclaringClass().getSimpleName() + "." + method.getName(),
                    method.getAnnotation(FrameworkAnnotation.class)));
        }

        TestSelectionResult result = TestSelectionResult.evaluate(context.getName(), cfg, metadata, engine);
        Log.info(TestSelectionReporter.format(cfg, result));
        if (result.isEmpty() && !cfg.dryRun()) {
            Log.error("[AnnotationMethodInterceptor] No test method matches the requested filters in '{}'", context.getName());
        }
        writeManifest(cfg, result);

        if (cfg.dryRun()) {
            return new ArrayList<>();
        }
        java.util.Set<String> selected = new java.util.HashSet<>(result.selected());
        List<IMethodInstance> filtered = new ArrayList<>();
        for (int i = 0; i < methods.size(); i++) {
            if (selected.contains(metadata.get(i).name())) {
                filtered.add(methods.get(i));
            }
        }
        return filtered;
    }

    private static void writeManifest(TestExecutionConfig cfg, TestSelectionResult result) {
        try {
            Path dir = Paths.get(System.getProperty("user.dir"), "target", "execution");
            Log.info("[AnnotationMethodInterceptor] Selection manifest: {}", ExecutionManifestWriter.write(dir, cfg, result));
        } catch (Exception e) {
            Log.warn("[AnnotationMethodInterceptor] Could not write selection manifest: {}", e.toString());
        }
    }
}
