package com.tests.API;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.Method;

/** The login response is written to the report: every credential-bearing property must be masked, descriptors must stay readable. */
public class WebApiTokenRedactionUnitTest {

    private static String redact(String json) throws Exception {
        Method m = Class.forName("com.gsl.api.core.WebApiSessionClient").getDeclaredMethod("redactTokens", String.class);
        m.setAccessible(true);
        return (String) m.invoke(null, json);
    }

    @Test
    public void everyTokenBearingPropertyIsMaskedAndDescriptorsAreKept() throws Exception {
        String body = "{\"accessToken\":\"A1\",\"encryptedAccessToken\":\"E1\",\"accessToken2\":\"A2\",\"encryptedAccessToken2\":\"E2\","
                + "\"licenseToken\":\"L1\",\"access_token\":\"S1\",\"access_token2\":\"S2\",\"refresh_token\":\"R1\","
                + "\"token_type\":\"bearer\",\"loginTokenSource\":\"ERP\",\"expires_in\":86400,\"userName\":\"web api5\"}";
        String out = redact(body);
        for (String secret : new String[]{"A1", "E1", "A2", "E2", "L1", "S1", "S2", "R1"}) {
            Assert.assertFalse(out.contains("\"" + secret + "\""), secret + " must be masked: " + out);
        }
        Assert.assertTrue(out.contains("\"token_type\":\"bearer\""), out);
        Assert.assertTrue(out.contains("\"loginTokenSource\":\"ERP\""), out);
        Assert.assertTrue(out.contains("\"userName\":\"web api5\""), out);
        Assert.assertTrue(out.contains("\"expires_in\":86400"), out);
    }
}
