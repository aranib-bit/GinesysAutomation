package com.gsl.utils.Selenium;

import com.gsl.driver.DriverManager;
import com.gsl.enums.WaitType;
import com.gsl.utils.Log;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * JavaScript-executor helpers for ExtJS form controls that don't expose
 * reliable DOM-level
 * signals to plain Selenium locators/waits: radio-group selection and readback
 * (see the note
 * above {@link #selectExtJsRadio(String)} on why ExtJS radios need this),
 * setting a combobox's
 * value directly via its {@code Ext.ComponentQuery} component (bypassing the
 * picker UI),
 * writing a grid cell's underlying store record, and appending a row to the
 * Price Information
 * grid.
 *
 * <p>
 * Prefer the {@link RadioFieldLabel}-typed overloads of
 * {@link #selectExtJsRadio} /
 * {@link #getSelectedExtJsRadioLabel} from page-object code — they keep
 * field-heading strings
 * out of page objects and in one typed enum location.
 */
public class ExtJsUtils {

    private ExtJsUtils() {
    }

    // ── ExtJS Radio Button Utilities ─────────────────────────────────────────
    //
    // ExtJS radio buttons do NOT update the DOM `checked` attribute when selected.
    // State is tracked internally; the only reliable DOM signal is the CSS class
    // `x-form-cb-checked` is added to the outer .x-form-item div, not the <input>.
    // Use descendant selector `.x-form-cb-checked .x-form-cb-label` to read the
    // label.
    // XPath attribute checks on `checked` will always fail — use JS for detection.

    /**
     * Implement this interface on enums that represent ExtJS radio-group field
     * labels.
     * Keeps field heading strings out of page-object code and in one typed
     * location.
     *
     * <pre>{@code
     * public enum VoucherDocumentFormLabel implements ExtJsUtils.RadioFieldLabel {
     *     ON_ACCOUNT("On Account:");
     *     ...
     * }
     * }</pre>
     */
    public interface RadioFieldLabel {
        String getFieldLabel();
    }

    // ── Enum-typed overloads (preferred — eliminates magic strings) ───────────

    /**
     * {@link RadioFieldLabel}-typed overload of
     * {@link #selectExtJsRadio(String, String)}.
     */
    public static void selectExtJsRadio(RadioFieldLabel field, String optionLabel) {
        selectExtJsRadio(field.getFieldLabel(), optionLabel);
    }

    /**
     * {@link RadioFieldLabel}-typed overload of
     * {@link #getSelectedExtJsRadioLabel(String)}.
     */
    public static String getSelectedExtJsRadioLabel(RadioFieldLabel field) {
        return getSelectedExtJsRadioLabel(field.getFieldLabel());
    }

    // ── String overloads (fallback / one-off usage) ───────────────────────────

    /**
     * Clicks a radio option on the page by its visible label text.
     * Use when only one radio group is present on the page.
     */
    public static void selectExtJsRadio(String optionLabel) {
        SeleniumUtils.click(
                By.xpath("//label[contains(@class,'x-form-cb-label') and normalize-space()='" + optionLabel + "']"),
                WaitType.CLICKABLE,
                "RADIO_" + optionLabel);
        JavascriptExecutorUtils.waitForExtJS();
    }

    /**
     * Clicks a radio option scoped to a named field label.
     * Use when multiple radio groups share the same option labels (e.g. two
     * "Yes/No" groups).
     *
     * @param fieldLabel  the field heading text, e.g. {@code "On Account:"}
     * @param optionLabel the option to select, e.g. {@code "Yes"} or {@code "No"}
     */
    public static void selectExtJsRadio(String fieldLabel, String optionLabel) {
        SeleniumUtils.click(
                By.xpath("//span[contains(@class,'x-form-item-label-text') and normalize-space()='" + fieldLabel + "']"
                        +
                        "/ancestor::div[contains(@class,'x-form-item')]" +
                        "//label[contains(@class,'x-form-cb-label') and normalize-space()='" + optionLabel + "']"),
                WaitType.CLICKABLE,
                "RADIO_" + fieldLabel + "_" + optionLabel);
        JavascriptExecutorUtils.waitForExtJS();
    }

    /**
     * Selects a Yes/No (or custom option) radio button scoped to a specific field
     * label within a container.
     * Modeled after the AP Voucher On Account radio pattern.
     * Features:
     * <ol>
     * <li><b>Container-scoping:</b> respects modal dialogs (e.g.
     * {@code WINDOW_CONTAINER}) to avoid background interference.</li>
     * <li><b>Existence check:</b> if the radio group is not present, returns false
     * safely without throwing TimeoutException.</li>
     * <li><b>Equals-guard:</b> if the target option is already checked, skips the
     * click to prevent unnecessary UI events.</li>
     * </ol>
     *
     * @param containerXpath optional container xpath prefix (e.g. modal window
     *                       xpath), or empty/null for whole page
     * @param fieldLabel     the field label text (e.g. "On Account:", "Is
     *                       Marketplace", "Logistics Applicable")
     * @param optionLabel    the option to select (e.g. "Yes", "No")
     * @return true if selected or already selected; false if not found on the page
     */
    public static boolean setExtJsRadio(String containerXpath, String fieldLabel, String optionLabel) {
        String container = (containerXpath == null || containerXpath.isBlank()) ? "" : containerXpath;
        By radioLocator = By
                .xpath(container + "//span[contains(@class,'x-form-item-label-text') and (normalize-space()='"
                        + fieldLabel + "' or contains(normalize-space(),'" + fieldLabel + "'))]" +
                        "/ancestor::div[contains(@class,'x-form-item')]" +
                        "//label[contains(@class,'x-form-cb-label') and normalize-space()='" + optionLabel + "']");

        if (!SeleniumUtils.isElementPresent(radioLocator, 1)) {
            Log.debug("[ExtJsUtils] Radio option '{}' for field '{}' not present — skipping", optionLabel, fieldLabel);
            return false;
        }

        String current = getSelectedExtJsRadioLabel(fieldLabel);
        if (current != null && current.equalsIgnoreCase(optionLabel)) {
            Log.debug("[ExtJsUtils] Radio '{}' for field '{}' already selected — skipping click", optionLabel,
                    fieldLabel);
            return true;
        }

        SeleniumUtils.click(radioLocator, WaitType.CLICKABLE, "RADIO_" + fieldLabel + "_" + optionLabel);
        JavascriptExecutorUtils.waitForExtJS();
        return true;
    }

    /**
     * Sets a Yes/No radio button within a container (e.g. modal window) using the
     * equals-guarded pattern.
     */
    public static boolean setExtJsYesNo(String containerXpath, String fieldLabel, boolean yes) {
        return setExtJsRadio(containerXpath, fieldLabel, yes ? "Yes" : "No");
    }

    /**
     * Sets a Yes/No radio button on the active page using the equals-guarded
     * pattern.
     */
    public static boolean setExtJsYesNo(String fieldLabel, boolean yes) {
        return setExtJsRadio(null, fieldLabel, yes ? "Yes" : "No");
    }

    /**
     * Sets a Yes/No radio button using an enum implementing
     * {@link RadioFieldLabel}.
     */
    public static boolean setExtJsYesNo(RadioFieldLabel field, boolean yes) {
        return setExtJsRadio(null, field.getFieldLabel(), yes ? "Yes" : "No");
    }

    /**
     * Returns the label text of the currently selected radio option on the page.
     * Use when only one radio group is present on the page.
     *
     * @return option label text (e.g. {@code "Yes"}), or {@code null} if nothing is
     *         selected
     */
    public static String getSelectedExtJsRadioLabel() {
        return (String) ((JavascriptExecutor) DriverManager.getDriver()).executeScript(
                "var label = document.querySelector('.x-form-cb-checked .x-form-cb-label');" +
                        "return label ? label.innerText.trim() : null;");
    }

    /**
     * Returns the selected radio option label for a specific named field.
     * Use when multiple radio groups are present on the same page.
     *
     * @param fieldLabel the field heading text, e.g. {@code "On Account:"}
     * @return option label text (e.g. {@code "Yes"}), or {@code null} if nothing is
     *         selected
     */
    public static String getSelectedExtJsRadioLabel(String fieldLabel) {
        return (String) ((JavascriptExecutor) DriverManager.getDriver()).executeScript(
                "var target = arguments[0];" +
                        "var fieldSpan = [...document.querySelectorAll('.x-form-item-label-text')]" +
                        "  .find(function(el){ return el.innerText.trim() === target; });" +
                        "if (!fieldSpan) return null;" +
                        "var formItem = fieldSpan.closest('.x-form-item');" +
                        "if (!formItem) return null;" +
                        "var label = formItem.querySelector('.x-form-cb-checked .x-form-cb-label');" +
                        "return label ? label.innerText.trim() : null;",
                fieldLabel);
    }

    // ────────────────────────────────────────────────────────────────────────

    /**
     * Sets an ExtJS combobox's value directly via {@code Ext.ComponentQuery},
     * looked up by its
     * {@code fieldLabel} config — expands the combo, loads its store, finds the
     * record whose
     * display field matches {@code displayValue}, and selects it, bypassing the
     * picker UI/typing.
     *
     * @throws org.openqa.selenium.JavascriptException if no combo has the given
     *                                                 field label, or
     *                                                 {@code displayValue} isn't
     *                                                 present in the store
     */
    public static void setExtJsComboByLabel(String fieldLabel, String displayValue) {
        String cleanLabel = fieldLabel.replace("'", "\\'").replaceAll(":$", "").trim();
        String escapedValue = displayValue.replace("'", "\\'").trim();

        String script = "var cleanLabel = '" + cleanLabel + "'.toLowerCase().replace(/[^a-z0-9]/g, '');" +
                "var targetVal = '" + escapedValue.toLowerCase() + "';" +
                "var wins = Ext.ComponentQuery.query('window');" +
                "var winCombos = null;" +
                "for (var w = 0; w < wins.length; w++) {" +
                "  if (wins[w].isVisible && wins[w].isVisible()) { winCombos = wins[w].query('combobox'); break; }" +
                "}" +
                "var combos = (winCombos && winCombos.length > 0) ? winCombos : Ext.ComponentQuery.query('combobox');" +
                "var c = null;" +
                "for (var i = 0; i < combos.length; i++) {" +
                "  var fl = (combos[i].fieldLabel || combos[i].name || '').toLowerCase().replace(/[^a-z0-9]/g, '');" +
                "  if (fl.length > 0 && (fl === cleanLabel || fl.indexOf(cleanLabel) >= 0 || cleanLabel.indexOf(fl) >= 0)) {" +
                "    c = combos[i]; break;" +
                "  }" +
                "}" +
                "if (!c) { throw 'Combo not found: ' + cleanLabel; }" +
                "var store = c.getStore();" +
                "if (store && store.getCount() === 0 && typeof store.load === 'function') {" +
                "  try { c.expand(); } catch(e) {}" +
                "}" +
                "var r = null;" +
                "if (store) {" +
                "  store.each(function(rec) {" +
                "    var disp = (rec.get(c.displayField) || '').toString().trim().toLowerCase();" +
                "    if (disp === targetVal || disp.indexOf(targetVal) >= 0 || targetVal.indexOf(disp) >= 0) { r = rec; return false; }"
                +
                "  });" +
                "}" +
                "if (r) {" +
                "  c.select(r);" +
                "  c.setValue(r.get(c.valueField));" +
                "  try { c.fireEvent('select', c, r); } catch(e) {}" +
                "  try { c.fireEvent('change', c, r.get(c.valueField), null); } catch(e) {}" +
                "  c.collapse();" +
                "  if (typeof c.validate === 'function') c.validate();" +
                "} else {" +
                "  throw 'Value not in store: ' + targetVal;" +
                "}";

        ((JavascriptExecutor) DriverManager.getDriver()).executeScript(script);
        JavascriptExecutorUtils.waitForExtJS();
    }

    /**
     * Writes {@code value} directly into a grid's underlying store record (selected
     * by
     * {@code gridIndex}/{@code rowIndex} and written to {@code dataIndex}) and
     * refreshes the
     * view — bypasses cell-editing UI entirely.
     */
    public static void setGridCellValue(
            WebDriver driver,
            int gridIndex,
            int rowIndex,
            String dataIndex,
            String value) {

        String script = "var grid = Ext.ComponentQuery.query('grid')[" + gridIndex + "];" +
                "if (!grid) return 'GRID_NOT_FOUND';" +

                "var store = grid.getStore();" +
                "var rec = store.getAt(" + rowIndex + ");" +
                "if (!rec) return 'ROW_NOT_FOUND';" +

                "rec.set('" + dataIndex + "', '" + value + "');" +
                "rec.commit();" +
                "grid.getView().refresh();" +

                "return 'OK';";

        JavascriptExecutor js = (JavascriptExecutor) DriverManager.getDriver();
        Object result = js.executeScript(script);
        System.out.println("JS Result: " + result);
    }

    /**
     * Same as {@link #setExtJsComboByLabel(String, String)}, but looks the combo up
     * by its
     * {@code name} config instead of {@code fieldLabel}.
     */
    public static void setExtJsComboByName(String name, String displayValue) {

        String script = "var c = Ext.ComponentQuery.query('combobox[name=\"" + name + "\"]')[0];" +
                "if (!c) throw 'Combo not found: " + name + "';" +

                "c.expand();" +
                "var store = c.getStore();" +

                "store.load({" +
                "  callback: function() {" +
                "    var r = null;" +
                "    var targetVal = '" + displayValue + "';" +
                "    store.each(function(record) {" +
                "      if (record.get(c.displayField) === targetVal) { r = record; return false; }" +
                "    });" +

                "    if (!r) throw 'Value not found: ' + targetVal;" +

                "    c.select(r);" +
                "    c.fireEvent('select', c, r);" +
                "    c.fireEvent('change', c, r.get(c.valueField));" +
                "    c.blur();" +
                "    c.collapse();" +
                "  }" +
                "});";

        ((JavascriptExecutor) DriverManager.getDriver()).executeScript(script);
    }

    /**
     * Adds a row to the Price Information grid ({@code itemId=grd_PriceInfo}) via
     * its underlying
     * store — converts {@code effectiveDate} to a JS {@code Date} on a
     * DD/MM/YYYY-safe path —
     * and, best-effort, opens the cell editor on the new row's RSP column to
     * trigger a UI refresh.
     */
    public static void addPriceInfo(LocalDate effectiveDate, double mrp, double rsp) {

        // Format date as DD/MM/YYYY
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String effDateStr = effectiveDate.format(formatter);

        JavascriptExecutor js = (JavascriptExecutor) DriverManager.getDriver();

        js.executeScript(
                "var priceGrid = Ext.ComponentQuery.query('grid[itemId=grd_PriceInfo]')[0];" +
                        "if (!priceGrid) throw 'Price grid not found';" +

                        "var priceStore = priceGrid.getStore();" +

                        // ✅ Convert string → JS Date (DD/MM/YYYY safe parsing)
                        "var parts = arguments[0].split('/');" +
                        "var effDate = new Date(parts[2], parts[1] - 1, parts[0]);" +

                        "var priceRec = priceStore.add({" +
                        "   effectiveDate: effDate," + // <-- MATCH grid dataIndex
                        "   rsp: arguments[1]," +
                        "   mrp: arguments[2]" +
                        "})[0];" +

                        "priceStore.commitChanges(); " + // ✅ commit to update UI

                        // Optional: start edit on RSP column to trigger UI refresh
                        "var pricePlugin = priceGrid.findPlugin('cellediting');" +
                        "if (pricePlugin) {" +
                        "   var rspCol = priceGrid.getColumnManager().getColumns()" +
                        "       .find(c => c.dataIndex === 'rsp');" +
                        "   pricePlugin.startEdit(priceRec, rspCol);" +
                        "}",

                effDateStr, // pass STRING
                rsp,
                mrp);
    }

    /**
     * Diagnostic utility: queries ExtJS visible windows and fields for client-side invalid state (VR-13).
     * Returns a semicolon-delimited summary string (e.g. "Vendor ID: This field is required"), or empty string if all valid.
     */
    public static String queryInvalidFields() {
        try {
            JavascriptExecutor js = (JavascriptExecutor) DriverManager.getDriver();
            Object res = js.executeScript(
                    "var inv = []; var wins = Ext.ComponentQuery.query('window'); var win = null;"
                    + "for (var w = 0; w < wins.length; w++) { if (wins[w].isVisible && wins[w].isVisible()) { win = wins[w]; break; } }"
                    + "var fields = win ? win.query('field') : Ext.ComponentQuery.query('field');"
                    + "for (var i = 0; i < fields.length; i++) {"
                    + "  var f = fields[i];"
                    + "  if (typeof f.isValid === 'function' && !f.isValid()) {"
                    + "    inv.push((f.fieldLabel || f.name || f.itemId || 'unknown') + ': ' + (typeof f.getActiveError === 'function' ? f.getActiveError() : 'invalid'));"
                    + "  }"
                    + "}"
                    + "return inv.join('; ');");
            return res != null ? res.toString().trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

}
