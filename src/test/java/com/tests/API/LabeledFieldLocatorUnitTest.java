package com.tests.API;

import com.gsl.utils.Selenium.field.FixedOption;
import com.gsl.utils.Selenium.field.LabeledFieldLocator;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Offline unit tests for central field locator and control utilities.
 */
public class LabeledFieldLocatorUnitTest {

    private static final String CONTAINER = "//div[contains(@class,'subledger-window')]";

    @Test
    public void testEscapeXpathLiteralSimple() {
        String res = LabeledFieldLocator.escapeXpathLiteral("Company Type");
        Assert.assertEquals(res, "'Company Type'");
    }

    @Test
    public void testEscapeXpathLiteralWithSingleQuote() {
        String res = LabeledFieldLocator.escapeXpathLiteral("Vendor's Branch");
        Assert.assertEquals(res, "\"Vendor's Branch\"");
    }

    @Test
    public void testEscapeXpathLiteralWithDoubleQuote() {
        String res = LabeledFieldLocator.escapeXpathLiteral("Format 10\" x 12\"");
        Assert.assertEquals(res, "'Format 10\" x 12\"'");
    }

    @Test
    public void testEscapeXpathLiteralWithMixedQuotes() {
        String res = LabeledFieldLocator.escapeXpathLiteral("Vendor's 10\" box");
        Assert.assertTrue(res.startsWith("concat("), "Mixed quotes should use concat: " + res);
    }

    @Test
    public void testInputForLocator() {
        By loc = LabeledFieldLocator.inputFor(CONTAINER, "Class Name:");
        String xpath = loc.toString();
        Assert.assertTrue(xpath.contains("Class Name"), "XPath should contain clean label: " + xpath);
        Assert.assertTrue(xpath.contains(CONTAINER), "XPath should be scoped to container: " + xpath);
        Assert.assertTrue(xpath.endsWith("//input"), "XPath should target input: " + xpath);
    }

    @Test
    public void testTextareaForLocator() {
        By loc = LabeledFieldLocator.textareaFor(CONTAINER, "Remarks");
        String xpath = loc.toString();
        Assert.assertTrue(xpath.contains("Remarks"), "XPath should contain label: " + xpath);
        Assert.assertTrue(xpath.endsWith("//textarea"), "XPath should target textarea: " + xpath);
    }

    @Test
    public void testFieldForLocator() {
        By loc = LabeledFieldLocator.fieldFor(CONTAINER, "Remarks");
        String xpath = loc.toString();
        Assert.assertTrue(xpath.contains("self::input or self::textarea"), "XPath should match input or textarea: " + xpath);
    }

    @Test
    public void testRadioForLocatorScopesToGroup() {
        By locYes = LabeledFieldLocator.radioFor(CONTAINER, "PAN Available", "Yes");
        String xpath = locYes.toString();
        Assert.assertTrue(xpath.contains("PAN Available"), "XPath must scope to group label: " + xpath);
        Assert.assertTrue(xpath.contains("normalize-space()='Yes'"), "XPath must select Yes option: " + xpath);
        Assert.assertTrue(xpath.contains("x-form-item") || xpath.contains("x-field"), "XPath must anchor on form item: " + xpath);
    }

    @Test
    public void testCheckboxForLocator() {
        By loc = LabeledFieldLocator.checkboxFor(CONTAINER, "TDS Applicable");
        String xpath = loc.toString();
        Assert.assertTrue(xpath.contains("TDS Applicable"), "XPath should contain label: " + xpath);
        Assert.assertTrue(xpath.contains("@type='checkbox'"), "XPath should match checkbox: " + xpath);
    }

    @Test
    public void testBoundlistOptionForLocator() {
        By loc = LabeledFieldLocator.boundlistOptionFor("Sundry Creditors");
        String xpath = loc.toString();
        Assert.assertTrue(xpath.contains("x-boundlist"), "XPath must be inside boundlist: " + xpath);
        Assert.assertTrue(xpath.contains("@data-qtip='Sundry Creditors'"), "XPath must match data-qtip: " + xpath);
        Assert.assertTrue(xpath.contains("Sundry Creditors"), "XPath must contain option text: " + xpath);
    }

    @Test
    public void testFixedOptionContract() {
        FixedOption opt = new FixedOption() {
            @Override
            public String label() {
                return "Company";
            }

            @Override
            public String dbCode() {
                return "C";
            }

            @Override
            public boolean isUiDefault() {
                return true;
            }
        };

        Assert.assertEquals(opt.label(), "Company");
        Assert.assertEquals(opt.dbCode(), "C");
        Assert.assertTrue(opt.isUiDefault());
    }
}
