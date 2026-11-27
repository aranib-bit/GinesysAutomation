package com.gsl.execution.selection;

/** Stable reason codes for why a method was left out; the first failing check (in declaration order) is recorded. */
public enum TestExclusionReason {
    UNANNOTATED,
    MODULE_MISMATCH,
    SUBMODULE_MISMATCH,
    OPERATION_MISMATCH,
    FEATURE_MISMATCH,
    SCOPE_MISMATCH,
    LIST_CHECK_MISMATCH,
    GROUP_MISMATCH,
    GROUP_UNRESOLVABLE,
    TYPE_MISMATCH,
    PLATFORM_MISMATCH,
    SPEED_MISMATCH,
    API_NOT_REQUESTED
}
