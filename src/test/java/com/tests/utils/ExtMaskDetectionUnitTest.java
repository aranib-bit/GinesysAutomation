package com.tests.utils;

import com.gsl.utils.Selenium.WaitUtils;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Fixture check for {@link WaitUtils#isExtMaskPresent}: the ExtJS disabled-component overlay
 * (Vendor TDS grids while "TDS Applicable" is unchecked) must NOT count as a loader, while real
 * loaders and modal masks must. Headless Chrome, no app/DB needed.
 * Run with {@code -Dtest=ExtMaskDetectionUnitTest -Denv=clone-staging}.
 */
public class ExtMaskDetectionUnitTest {

    private WebDriver driver;

    @BeforeClass
    public void start() {
        WebDriverManager.chromedriver().setup();
        ChromeOptions o = new ChromeOptions();
        o.addArguments("--headless=new", "--window-size=1200,800");
        driver = new ChromeDriver(o);
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        if (driver != null) driver.quit();
    }

    private boolean detect(String bodyHtml) {
        driver.get("data:text/html;charset=utf-8," + java.net.URLEncoder.encode(
                "<html><body style='margin:0'>" + bodyHtml + "</body></html>",
                java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20"));
        return WaitUtils.isExtMaskPresent(driver);
    }

    private static final String OVERLAY =
            "position:absolute;left:0;top:0;width:600px;height:400px;";

    @Test
    public void disabledComponentOverlayIsNotALoader() {
        assertFalse(detect("<div class='x-container x-item-disabled x-masked' style='position:relative;width:600px;height:400px'>"
                + "<div class='x-mask x-border-box' id='ext-element-80' style='" + OVERLAY + "'>"
                + "<div class='x-mask-msg' style='display:none'><div class='x-mask-msg-inner'>"
                + "<div class='x-mask-msg-text'></div></div></div></div></div>"));
    }

    @Test
    public void loadMaskComponentOverDisabledHostIsStillALoader() {
        assertTrue(detect("<div class='x-container x-item-disabled x-masked' style='position:relative;width:600px;height:400px'>"
                + "<div class='x-mask x-component' id='loadmask-1' style='" + OVERLAY + "'>"
                + "<div class='x-mask-msg' style='position:absolute;left:100px;top:100px'>"
                + "<div class='x-mask-loading x-mask-msg-inner'><div class='x-mask-msg-text'>Loading...</div></div>"
                + "</div></div></div>"));
    }

    @Test
    public void messageMaskOverDisabledHostIsStillALoader() {
        assertTrue(detect("<div class='x-container x-item-disabled x-masked' style='position:relative;width:600px;height:400px'>"
                + "<div class='x-mask x-border-box' style='" + OVERLAY + "'>"
                + "<div class='x-mask-msg' style='position:absolute;left:100px;top:100px'>"
                + "<div class='x-mask-msg-inner'><div class='x-mask-msg-text'>Saving...</div></div></div></div></div>"));
    }

    @Test
    public void windowModalMaskIsStillALoader() {
        assertTrue(detect("<div class='x-mask x-border-box' style='position:fixed;left:0;top:0;width:1200px;height:800px;z-index:100'></div>"));
    }

    @Test
    public void enabledHostOverlayIsNotSkipped() {
        assertTrue(detect("<div class='x-container x-masked' style='position:relative;width:600px;height:400px'>"
                + "<div class='x-mask x-border-box' style='" + OVERLAY + "'></div></div>"));
    }
}
