package com.tests.API;

import com.gsl.api.validator.ApiAssert;
import com.gsl.api.validator.ApiResult;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Explicit API assertions: they collect rows instead of throwing, and a failure names the expected and the actual value. */
public class ApiAssertUnitTest {

    private static final String OK_BODY = "{\"success\":true,\"result\":{\"docScheme\":\"VP/02453/26-27\",\"code\":\"12345\"}}";

    @Test
    public void aCleanCreateResponsePassesEveryCheck() {
        ApiResult r = ApiResult.of(200, OK_BODY, 120);
        ApiAssert a = ApiAssert.on("Response").statusIn(r, 200, 201).jsonEquals(r, "success", true)
                .jsonNotBlank(r, "result.docScheme").jsonNotBlank(r, "result.code");
        Assert.assertTrue(a.allPassed(), String.valueOf(a.failures()));
        Assert.assertEquals(a.rows().size(), 4);
        Assert.assertEquals(r.jsonString("result.docScheme"), "VP/02453/26-27");
    }

    @Test
    public void aWrongStatusFailsWithExpectedAndActual() {
        ApiResult r = ApiResult.of(200, OK_BODY, 5);
        ApiAssert a = ApiAssert.on("Negative").status(r, 409);
        Assert.assertFalse(a.allPassed());
        Assert.assertEquals(a.failures().size(), 1);
        Assert.assertTrue(a.failures().get(0).contains("expected 409, got 200"), a.failures().get(0));
    }

    @Test
    public void aFailedStatusCheckCarriesTheStartOfTheBodySoTheReasonIsVisible() {
        ApiResult refused = ApiResult.of(400, "{\"message\":\"TDS amount is invalid\",\n  \"success\":false}", 5);
        ApiAssert a = ApiAssert.on("Response").statusIn(refused, 200, 201);
        Assert.assertTrue(a.failures().get(0).contains("expected 200 or 201, got 400 [body: {\"message\":\"TDS amount is invalid\","), a.failures().get(0));
        // A passing check stays clean: no body noise on success.
        Assert.assertEquals(ApiAssert.on("Response").statusIn(ApiResult.of(201, "{}", 1), 200, 201).rows().get(0).actual(), "201");
        // A very long body is cut.
        String longBody = "x".repeat(2000);
        Assert.assertTrue(ApiAssert.on("R").status(ApiResult.of(500, longBody, 1), 200).rows().get(0).actual().length() < 460);
    }

    @Test
    public void successFalseAndMissingFieldsAreFailures() {
        ApiResult r = ApiResult.of(200, "{\"success\":false,\"error\":\"Document scheme exhausted\"}", 5);
        ApiAssert a = ApiAssert.on("Response").jsonEquals(r, "success", true).jsonNotBlank(r, "result.docScheme");
        Assert.assertEquals(a.failures().size(), 2);
    }

    @Test
    public void aBodyThatIsNotJsonNeverThrows() {
        ApiResult r = ApiResult.of(502, "<html>Bad gateway</html>", 5);
        Assert.assertNull(r.jsonString("success"));
        ApiAssert a = ApiAssert.on("Response").statusIn(r, 200, 201).jsonEquals(r, "success", true);
        Assert.assertEquals(a.failures().size(), 2);
        Assert.assertTrue(a.failures().get(0).contains("expected 200 or 201, got 502"), a.failures().get(0));
    }

    @Test
    public void equalAndThatCompareReadBackValues() {
        ApiAssert a = ApiAssert.on("Read-back").equal("status", "P", "P").that("rootview status", "P or U", "N", false);
        Assert.assertEquals(a.rows().size(), 2);
        Assert.assertEquals(a.failures().size(), 1);
    }
}
