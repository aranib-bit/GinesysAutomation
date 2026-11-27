package com.tests;

import com.gsl.enums.ApiPlatform;

/**
 * Base class of API tests that run against PUBLICAPI (OAuth2 client credentials, no pooled account). {@link APITest} already
 * supports this through {@code targetPlatform()}; this class just names it. Requires {@code publicapi.enabled=yes} and a real
 * client id in the environment's {@code api.properties}.
 */
public abstract class PublicApiTest extends APITest {

    @Override
    protected ApiPlatform targetPlatform() {
        return ApiPlatform.PUBLICAPI;
    }
}
