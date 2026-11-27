package com.gsl.pages.pagecomponent.Finance.Operations.Common.columnfilter;

/** Internal: a flyout driver's way to stop with a typed reason; {@link ListColumnOperations} turns it into an {@link OperationResult}. */
final class OperationFailure extends RuntimeException {

    private final transient OperationResult.Reason reason;

    OperationFailure(OperationResult.Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    OperationResult.Reason reason() {
        return reason;
    }
}
