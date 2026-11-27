package com.gsl.utils.Selenium.field;

import org.openqa.selenium.By;

/**
 * Central locator factory for form controls scoped to a container window/panel.
 * Produces robust XPath locators anchored to visible label text without numeric IDs or unstable indices.
 *
 * <p>Reference: {@code docs/ui/CENTRAL_FIELD_UTILITY_PLAN.md} and
 * {@code docs/ui/LOCATOR_CREATION_GUIDE.md}.
 */
public final class LabeledFieldLocator {

    private LabeledFieldLocator() {
        // Utility class
    }

    /**
     * Builds XPath for an input element associated with a label within the specified container scope.
     * Handles exact label matches, optional colons, and span wrapping.
     */
    public static By inputFor(String containerXpath, String fieldLabel) {
        String clean = cleanLabel(fieldLabel);
        String escaped = escapeXpathLiteral(clean);
        String escapedColon = escapeXpathLiteral(clean + ":");
        return By.xpath(containerXpath
                + "//label[.//span[normalize-space()=" + escaped + " or normalize-space()=" + escapedColon + " or contains(normalize-space()," + escaped + ")]"
                + " or normalize-space()=" + escaped + " or normalize-space()=" + escapedColon + " or contains(normalize-space()," + escaped + ")]"
                + "/following-sibling::div//input");
    }

    /**
     * Builds XPath for a textarea element associated with a label within the container scope.
     */
    public static By textareaFor(String containerXpath, String fieldLabel) {
        String clean = cleanLabel(fieldLabel);
        String escaped = escapeXpathLiteral(clean);
        String escapedColon = escapeXpathLiteral(clean + ":");
        return By.xpath(containerXpath
                + "//label[.//span[normalize-space()=" + escaped + " or normalize-space()=" + escapedColon + " or contains(normalize-space()," + escaped + ")]"
                + " or normalize-space()=" + escaped + " or normalize-space()=" + escapedColon + " or contains(normalize-space()," + escaped + ")]"
                + "/following-sibling::div//textarea");
    }

    /**
     * Builds XPath for an input or textarea element associated with a label.
     */
    public static By fieldFor(String containerXpath, String fieldLabel) {
        String clean = cleanLabel(fieldLabel);
        String escaped = escapeXpathLiteral(clean);
        String escapedColon = escapeXpathLiteral(clean + ":");
        return By.xpath(containerXpath
                + "//label[.//span[normalize-space()=" + escaped + " or normalize-space()=" + escapedColon + " or contains(normalize-space()," + escaped + ")]"
                + " or normalize-space()=" + escaped + " or normalize-space()=" + escapedColon + " or contains(normalize-space()," + escaped + ")]"
                + "/following-sibling::div//*[self::input or self::textarea]");
    }

    /**
     * Builds XPath for a radio option scoped to its radio group label within the container.
     */
    public static By radioFor(String containerXpath, String groupLabel, String optionLabel) {
        String cleanGroup = cleanLabel(groupLabel);
        String escapedGroup = escapeXpathLiteral(cleanGroup);
        String escapedOption = escapeXpathLiteral(optionLabel);
        return By.xpath(containerXpath
                + "//label[.//span[contains(normalize-space()," + escapedGroup + ")] or contains(normalize-space()," + escapedGroup + ")]"
                + "/ancestor::*[contains(@class,'x-form-item') or contains(@class,'x-form-type-radio') or contains(@class,'x-field')][1]"
                + "//label[contains(@class,'x-form-cb-label') and normalize-space()=" + escapedOption + "]");
    }

    /**
     * Builds XPath for a standalone checkbox by its visible label.
     */
    public static By checkboxFor(String containerXpath, String fieldLabel) {
        String clean = cleanLabel(fieldLabel);
        String escaped = escapeXpathLiteral(clean);
        return By.xpath(containerXpath
                + "//label[normalize-space()=" + escaped + "] | "
                + containerXpath + "//input[@type='checkbox' and following-sibling::label[normalize-space()=" + escaped + "]]");
    }

    /**
     * Root XPath for the active, visible ExtJS boundlist container.
     */
    public static String boundlistRootXpath() {
        return "//div[contains(@class,'x-boundlist') and not(contains(@class,'x-boundlist-hidden')) and not(contains(@style,'display: none'))]";
    }

    /**
     * Builds XPath for a boundlist option matching optionText inside the active boundlist.
     */
    public static By boundlistOptionFor(String optionText) {
        String escaped = escapeXpathLiteral(optionText);
        String upperEscaped = escapeXpathLiteral(optionText.toUpperCase());
        return By.xpath(boundlistRootXpath()
                + "//*[contains(@class,'x-boundlist-item') and ("
                + ".//td[@data-qtip=" + escaped + " or @data-qtip=" + upperEscaped + "]"
                + " or @data-qtip=" + escaped + " or @data-qtip=" + upperEscaped
                + " or normalize-space()=" + escaped + " or normalize-space()=" + upperEscaped
                + " or .//td[normalize-space()=" + escaped + " or normalize-space()=" + upperEscaped + "]"
                + " or contains(translate(., 'abcdefghijklmnopqrstuvwxyz', 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'), " + upperEscaped + ")"
                + ")]");
    }

    /**
     * Escapes a string literal for safe inclusion inside an XPath expression.
     */
    public static String escapeXpathLiteral(String text) {
        if (text == null) {
            return "''";
        }
        if (!text.contains("'")) {
            return "'" + text + "'";
        }
        if (!text.contains("\"")) {
            return "\"" + text + "\"";
        }
        return "concat('" + text.replace("'", "',\"'\",'") + "')";
    }

    private static String cleanLabel(String label) {
        if (label == null) {
            return "";
        }
        String s = label.trim();
        while (s.endsWith(":")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }
}
