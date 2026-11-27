package com.gsl.enums;

/**
 * Why/how a test is classified for execution — independent of the business feature or operation it
 * exercises. A test may carry several scopes (e.g. a mandatory ADD test that is also part of the
 * sanity set); the selection engine never infers one scope from another.
 */
public enum TestScope {
    MANDATORY,
    SANITY,
    REGRESSION
}
