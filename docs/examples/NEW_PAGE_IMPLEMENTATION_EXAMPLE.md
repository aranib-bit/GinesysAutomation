# New Page / Locator Implementation Example

Patterns for adding a page object, locators and label enums. Full procedure: `docs/ui/LOCATOR_CREATION_GUIDE.md`, `docs/ui/ENUM_AND_LABEL_STANDARDS.md`, `docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md`.

## 1. Nested `Loc` class with a `String.format` locator
**Source:** `src/main/java/com/gsl/pages/Finance/Operations/Common/SelectDocumentPopup.java`
```java
public class SelectDocumentPopup {

    private static final class Loc {
        static final String CHECKBOX_EXTJS_XPATH =
                "//div[normalize-space()='%s']/ancestor::tr//td[contains(@class,'x-grid-cell-first')]//div[contains(@class,'x-grid-checkcolumn')]";
    }

    public SelectDocumentPopup selectDocument(String documentNumber) {
        WebDriver driver = DriverManager.getDriver();
        By checkboxBy = By.xpath(String.format(Loc.CHECKBOX_EXTJS_XPATH, documentNumber));
        JavascriptExecutorUtils.resetGridScrollToTop();
        ...
```
Why it is a good pattern: anchored on the visible text (`normalize-space()`), climbs to the row (`ancestor::tr`), uses stable ExtJS class names (`x-grid-cell-first`, `x-grid-checkcolumn`), no numeric ids, no `[n]` index; the driver comes from `DriverManager`; waits and timings come from `WaitConfig` (`selectDocGridLoadBufferMs`) rather than literals.

## 2. Shared label enum with locator helpers
**Source:** `src/main/java/com/gsl/pages/enums/CommonButton.java`
```java
public enum CommonButton {
    OK("OK"), YES("Yes"), NO("No"), CANCEL("Cancel"), PROCEED("Proceed"),
    CONTINUE("Continue"), ACCEPT("Accept"), SELECT("Select"), ADD("Add");
    ...
    public By locator() { return By.xpath("//span[normalize-space()='" + label + "']"); }
    public By scopedLocator(String containerXpath) {
        return By.xpath(containerXpath + "//span[normalize-space()='" + label + "']");
    }
}
```
Use at the call site, never store the result in a field: `SeleniumUtils.click(CommonButton.OK.locator(), WaitType.CLICKABLE, "OK_BUTTON_CONFIRM");` (`DocumentMessageBox`). Its Javadoc rules: page-specific buttons stay in the owning page's `Loc`; context-specific Finance popup buttons belong to `DocumentPopup.ButtonText`; `normalize-space()=` is used because `text()=` failed on ExtJS-padded spans.

## 3. Field-label enum implementing a utility interface
**Source:** `src/main/java/com/gsl/pages/enums/Finance/Operations/General/VoucherDocumentFormLabel.java`
```java
public enum VoucherDocumentFormLabel implements ExtJsUtils.RadioFieldLabel {
    ON_ACCOUNT("On Account:");
    ...
    @Override public String getFieldLabel() { return fieldLabel; }
}
```
A generic utility (`ExtJsUtils.selectExtJsRadio`) takes the interface; the domain enum supplies the text - the layering rule in `docs/conventions/utility-layering.md`. See also `PaymentInfoLabel` (`PAYMENT_MODE("Payment Mode:")`, ...) and `XpathUtils.LabelEnum`/`FormSection`.

## Recipe for a new page
1. Menu enum entry (`OperationsMenuType`/`SetupMenuType`) and `NavigationUtils` call returning the page class.
2. Label/button enums for hard-coded texts; page-only locators in a private nested `Loc`.
3. Page class implements `VerifiablePage` (confirm the right page from a live DOM header); methods log via `Log`/`ReportLogger`, interact via `SeleniumUtils`/`ActionUtils` with a `WaitType`, and return `this` or the next page.
4. No `PageFactory`/`@FindBy`; no `Thread.sleep` (use `WaitUtils`/`WaitConfig`); no Ext.* state injection for actions.

## What not to copy
- `//TODO-` placeholder locators (`VoucherMainGridBase.EDIT_ICON`, `SEARCH_BOX`, `UNPOST_BUTTON`).
- Direct `Uninterruptibles.sleepUninterruptibly` timing buffers unless values come from config as here.
- Truncated-text workaround xpaths ("ave", "ancel", "K") - owned by their own `Loc` classes.

## Source of Truth
`SelectDocumentPopup.java` (lines 25-64), `CommonButton.java`, `VoucherDocumentFormLabel.java`, `PaymentInfoLabel.java`, `XpathUtils.java`.

## Status
Verified

## Last Reviewed
2026-11-19

## Known Gaps
No complete new-page walk-through from screenshot is excerpted; see the locator creation guide once written.
