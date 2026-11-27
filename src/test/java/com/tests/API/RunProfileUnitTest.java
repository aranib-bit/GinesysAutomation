package com.tests.API;

import com.gsl.annotations.FrameworkAnnotation;
import com.gsl.enums.ApiPlatform;
import com.gsl.enums.TestType;
import com.gsl.reports.RunProfile;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/** The per-test run-profile line keeps data source, run mode and validation switches apart. */
public class RunProfileUnitTest {

    // Stand-ins named like the real test base classes: RunProfile matches by simple name (main code cannot see com.tests.*).
    static class WebTest {}
    static class APITest {}
    static class WebApiTest {}
    static class PublicApiTest {}
    static class MobileTest {}
    static class MultiContextTest {}
    static class PlainUi extends WebTest {}
    static class ApiChild extends APITest {}
    static class Unrelated {}

    @FrameworkAnnotation(type = TestType.API, platform = ApiPlatform.PUBLICAPI)
    void annotatedApi() {}

    @FrameworkAnnotation
    void annotatedDefault() {}

    private static FrameworkAnnotation fa(String method) throws Exception {
        return RunProfileUnitTest.class.getDeclaredMethod(method).getAnnotation(FrameworkAnnotation.class);
    }

    @Test
    public void runModeComesFromTheClassChain() {
        Assert.assertEquals(RunProfile.runMode(PlainUi.class, null), "UI (browser)");
        Assert.assertEquals(RunProfile.runMode(ApiChild.class, null), "API: WEBAPI (default platform)");
        Assert.assertEquals(RunProfile.runMode(WebApiTest.class, null), "API: WEBAPI");
        Assert.assertEquals(RunProfile.runMode(PublicApiTest.class, null), "API: PUBLICAPI");
        Assert.assertEquals(RunProfile.runMode(MobileTest.class, null), "Mobile (Appium)");
        Assert.assertTrue(RunProfile.runMode(MultiContextTest.class, null).startsWith("Multi-context"));
    }

    @Test
    public void unrelatedClassWithNoAnnotationIsUi() {
        Assert.assertEquals(RunProfile.runMode(Unrelated.class, null), "UI (browser)");
    }

    @Test
    public void annotationDecidesOnlyWhenTheClassChainSaysNothingAndTypeIsNotWeb() throws Exception {
        Assert.assertEquals(RunProfile.runMode(Unrelated.class, fa("annotatedApi")), "API: PUBLICAPI");
        Assert.assertEquals(RunProfile.runMode(Unrelated.class, fa("annotatedDefault")), "UI (browser)");
        // The class chain wins over a default (WEB) annotation: an API test class is never reported as UI.
        Assert.assertEquals(RunProfile.runMode(ApiChild.class, fa("annotatedDefault")), "API: WEBAPI (default platform)");
    }

    @Test
    public void lineKeepsTheThreePartsSeparate() {
        String line = RunProfile.format("DB", "UI (browser)", RunProfile.validationAreasOn(true, true, true));
        Assert.assertEquals(line, "Run profile | Data source: DB | Run mode: UI (browser) | Validation switches on: UI, API, DB");
        // Data source never leaks into run mode: an API-sourced UI test is still a UI test.
        String apiData = RunProfile.format("API", RunProfile.runMode(PlainUi.class, null), List.of("UI"));
        Assert.assertTrue(apiData.contains("Data source: API") && apiData.contains("Run mode: UI (browser)"));
    }

    @Test
    public void anApiRunSaysUiIsNotApplicableInsteadOfListingItAsEnabled() {
        String line = RunProfile.format("DB", "API: WEBAPI", RunProfile.validationAreasOn(true, true, true));
        Assert.assertEquals(line, "Run profile | Data source: DB | Run mode: API: WEBAPI | Validation switches on: API, DB (UI: n/a, no browser)");
        Assert.assertTrue(RunProfile.format("DB", "API: PUBLICAPI", List.of("UI")).endsWith("none (UI: n/a, no browser)"));
        // UI runs are untouched.
        Assert.assertEquals(RunProfile.format("DB", "UI (browser)", RunProfile.validationAreasOn(true, true, true)),
                "Run profile | Data source: DB | Run mode: UI (browser) | Validation switches on: UI, API, DB");
    }

    @Test
    public void validationAreasOnHandlesAllOff() {
        Assert.assertTrue(RunProfile.validationAreasOn(false, false, false).isEmpty());
        Assert.assertTrue(RunProfile.format("EXCEL", "UI (browser)", List.of()).endsWith("none"));
    }
}
