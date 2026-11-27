package com.tests.API;

import com.gsl.reports.ReportBodyTrimmer;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** An over-size API body is cut down for the report but still says how much was left out. */
public class ReportBodyTrimmerUnitTest {

    private static String items(int n) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < n; i++) sb.append(i == 0 ? "" : ",").append("{\"id\":").append(i).append(",\"site\":\"Hena Embroidery\"}");
        return sb.append("]").toString();
    }

    @Test
    public void aSmallBodyIsReturnedUntouched() {
        String body = "{\"a\":1,\"list\":[1,2,3]}";
        assertEquals(ReportBodyTrimmer.trim(body, 20000, 5), body);
    }

    @Test
    public void unlimitedMeansNoChange() {
        String body = "{\"list\":" + items(300) + "}";
        assertEquals(ReportBodyTrimmer.trim(body, 0, 5), body);
    }

    @Test
    public void aBigArrayIsCutToTheFirstItemsWithACountMarker() {
        String body = "{\"status\":0,\"message\":\"ok\",\"result\":{\"totalRecords\":177,\"items\":" + items(177) + "}}";
        String out = ReportBodyTrimmer.trim(body, 1000, 5);
        assertTrue(out.contains("\"totalRecords\":177"), "scalars stay");
        assertTrue(out.contains("\"message\":\"ok\""));
        assertTrue(out.contains("172 more items trimmed: showing 5 of 177"), out);
        assertFalse(out.contains("\"id\":6,"), "only the first items are kept");
        assertTrue(out.length() < body.length() / 4);
    }

    @Test
    public void nestedArraysAreTrimmedToo() {
        String body = "{\"a\":[{\"b\":" + items(50) + "},{\"b\":" + items(50) + "}]}";
        String out = ReportBodyTrimmer.trim(body, 600, 3);
        assertTrue(out.contains("47 more items trimmed: showing 3 of 50"), out);
    }

    @Test
    public void aBodyThatIsStillTooBigOrNotJsonIsCutWithAMarker() {
        String text = "x".repeat(500);
        String out = ReportBodyTrimmer.trim(text, 100, 5);
        assertTrue(out.startsWith("x".repeat(100)));
        assertTrue(out.contains("[truncated: showing 100 of 500 characters]"), out);
    }

    @Test
    public void aLargerLimitKeepsMoreForFailures() {
        String body = "{\"error\":\"" + "e".repeat(5000) + "\"}";
        assertTrue(ReportBodyTrimmer.trim(body, 1000, 5).contains("[truncated"));
        assertEquals(ReportBodyTrimmer.trim(body, 100000, 5), body);
    }
}
