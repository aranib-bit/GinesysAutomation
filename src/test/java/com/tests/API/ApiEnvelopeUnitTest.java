package com.tests.API;

import com.gsl.api.core.ApiEnvelope;
import org.testng.annotations.Test;

import static org.testng.Assert.*;

public class ApiEnvelopeUnitTest {

    @Test
    public void topLevelSuccessReadsOnlyTheEnvelope() {
        assertEquals(ApiEnvelope.topLevelSuccess("{\"data\":[{\"success\":false}],\"success\":true}"), Boolean.TRUE);
        assertEquals(ApiEnvelope.topLevelSuccess("{ \"success\" : false , \"error\":\"x\"}"), Boolean.FALSE);
        assertNull(ApiEnvelope.topLevelSuccess("{\"data\":[{\"success\":false}]}"));
        assertNull(ApiEnvelope.topLevelSuccess("[1,2]"));
        assertNull(ApiEnvelope.topLevelSuccess("not json"));
        assertNull(ApiEnvelope.topLevelSuccess(""));
        assertNull(ApiEnvelope.topLevelSuccess(null));
    }

    @Test
    public void containsSuccessFalseIgnoresWhitespaceWithoutCopying() {
        assertTrue(ApiEnvelope.containsSuccessFalse("{\"success\" :\n false}"));
        assertFalse(ApiEnvelope.containsSuccessFalse("{\"success\":true,\"x\":\"false\"}"));
        assertFalse(ApiEnvelope.containsSuccessFalse(null));
    }

    @Test
    public void hugeBodyIsCheapToScan() {
        StringBuilder sb = new StringBuilder("{\"status\":\"ok\",\"data\":[");
        for (int i = 0; i < 200_000; i++) sb.append(i == 0 ? "" : ",").append("{\"id\":").append(i).append(",\"name\":\"abcdefghij\"}");
        sb.append("],\"success\":true}");
        long t = System.nanoTime();
        assertEquals(ApiEnvelope.topLevelSuccess(sb.toString()), Boolean.TRUE);
        assertFalse(ApiEnvelope.containsSuccessFalse(sb.toString()));
        assertTrue((System.nanoTime() - t) / 1_000_000 < 2000, "scan of ~8 MB should take well under 2 s");
    }
}
