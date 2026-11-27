package com.gsl.execution;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.enums.AppFeature;

import java.util.EnumSet;
import java.util.Set;

/**
 * The {@link AppFeature}s declared (via {@link FrameworkAnnotation#features()}) on the test method running on THIS thread.
 * Set by {@code TestListener.onTestStart} (which runs on the same thread as the test body, also with parallel data providers),
 * cleared when the test finishes. Lets shared flow code switch an optional capability on only for the tests tagged with it
 * (e.g. {@link AppFeature#ATTACHMENT}) without a global flag, so every other test that reuses the same flow is untouched.
 */
public final class CurrentTest {

    private static final ThreadLocal<Set<AppFeature>> FEATURES = new ThreadLocal<>();

    private CurrentTest() {}

    public static void start(FrameworkAnnotation annotation) {
        EnumSet<AppFeature> f = EnumSet.noneOf(AppFeature.class);
        if (annotation != null) {
            f.addAll(java.util.Arrays.asList(annotation.features()));
        }
        FEATURES.set(f);
    }

    public static void clear() {
        FEATURES.remove();
    }

    public static boolean has(AppFeature feature) {
        Set<AppFeature> f = FEATURES.get();
        return f != null && f.contains(feature);
    }
}
