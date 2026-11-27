package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

/**
 * Raised by {@link OperationResult#orThrow()}. Carries the typed result so failure classifiers
 * ({@code FailureClassifier}, {@code RootCauseClassifier}) can read the reason and the step trail instead of
 * pattern-matching a message.
 */
public class ListOperationFailedException extends RuntimeException {

    private final transient OperationResult result;

    public ListOperationFailedException(OperationResult result) {
        super(result.describe());
        this.result = result;
    }

    public OperationResult result() {
        return result;
    }
}
