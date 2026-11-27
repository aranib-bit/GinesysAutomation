package com.tests;

/**
 * Base class of API tests that run against WEBAPI (the internal API the web app itself calls): a pooled account logs in with the
 * two-token login, exactly as {@link APITest} does today. It exists so a test says what it is, and so the PUBLICAPI counterpart
 * ({@link PublicApiTest}) has a sibling; behaviour is {@link APITest}'s, unchanged.
 */
public abstract class WebApiTest extends APITest {
}
