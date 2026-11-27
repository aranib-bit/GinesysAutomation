# UI Implementation Examples

Verified excerpts from the repository. They are **patterns**, not templates: do not copy ids, data or credentials. Full runnable references: [EXAMPLE_INDEX](../examples/EXAMPLE_INDEX.md).

## 1. Test class (declarative)
Source: `com.tests.Finance.Operations.Vouchers.CreateGeneralVoucher`
```java
@ApiFlow(FinanceApiPattern.GENERAL_VOUCHER)
public class CreateGeneralVoucher extends WebTest {
    @FrameworkAnnotation(value = TestAuthor.ARANI, module = MainModuleType.FINANCE,
        subModule = "FinanceGenVoucher", operation = AppOperation.ADD)
    @TestCaseId("FIN-GV-ADD-COMBO")
    @Test(dataProvider = "FinanceGeneralVoucherData",
          dataProviderClass = MergedFinGeneralVoucherDataSupplier.class)
    public void createGeneralVoucher(UserCredential user, MergedFinanceGeneralVoucherData data)
```
Flow: login via `SessionManager.ensureLoggedIn(...)` -> `NavigationUtils.navigateToFinanceSideMenu(home, MainMenuType.OPERATIONS, OperationsMenuType.CATEGORY, GeneralVoucherListPage.class)` -> `listPage.clickAdd()` -> deferred blank-form UI capture -> `testData.getScenarioType().execute(testData, addPage)`. Reusable: the whole skeleton. Specific: the scenario enum and data class.

## 2. Locator in a `Loc` class with a template
Source: `SelectDocumentPopup`
```java
private static final class Loc {
    static final String CHECKBOX_EXTJS_XPATH =
        "//div[normalize-space()='%s']/ancestor::tr//td[contains(@class,'x-grid-cell-first')]//div[contains(@class,'x-grid-checkcolumn')]";
}
By checkboxBy = By.xpath(String.format(Loc.CHECKBOX_EXTJS_XPATH, documentNumber));
```
Reusable: anchor on value text, climb to the row, target the stable checkcolumn class.

## 3. Label from an enum feeding a locator
Source: `PaymentInformationPopup` + `PaymentInfoLabel`
```java
private static final By PAYMENT_MODE_TRIGGER = By.xpath(
    "//span[normalize-space()='" + PaymentInfoLabel.PAYMENT_MODE.label() + "']/ancestor::label" /* ... */);
```
Reusable: one enum constant owns the rendered text `Payment Mode:`.

## 4. Shared button enum
Source: `CommonButton`
```java
SeleniumUtils.click(CommonButton.OK.locator(), WaitType.CLICKABLE, "OK_BUTTON_CONFIRM");
CommonButton.YES.scopedLocator("//div[contains(@class,'x-message-box')]");
```

## 5. Combo/radio through the helper
`ExtJsUtils.setExtJsComboByLabel(String fieldLabel, String displayValue)`, `ExtJsUtils.selectExtJsRadio(RadioFieldLabel field, String optionLabel)` with `VoucherDocumentFormLabel.ON_ACCOUNT`.

## 6. Popup post-save handling
`PostSaveDialogHandler.forDomain(domain).handle(popup, spec)` and `VoucherSaveFlowSteps.clickSave/handlePostSaveDialogs/verifySaveResult/closeVoucherPage`, each wrapped in `StepExecutor.step(...)`; the step name is the report contract.

## 7. Grid column operations
`GridColumnMenu.filterByContains(...)`, `sortAscending(...)` on an `IVoucherListColumn`; exercised in `GridColumnMenuSmokeVerification` (profile `gridcolumnmenu-smoke`).

## 8. Validation
`GeneralVoucherUiValidation` (`FIN-GV-UI-ADD`, `-ADD-FLOW`, `-EDIT`, `-NET-AMOUNT`), profile `gv-ui`.

## Worked example: screenshot to locator
**Given:** a screenshot of the *Payment Information* popup showing a text field labelled `Reference:` and an `OK` button. Task: automate filling Reference and confirming.

1. **Read the screenshot.** Control 1: text field, label `Reference:`. Control 2: button `OK`. Owner: the payment popup, class family `PaymentInformationPopup`.
2. **Search existing.** `PaymentInfoLabel.REFERENCE` ("Reference:") and `PaymentInformationPopup.REFERENCE` / `OK_BUTTON` already exist -> **reuse, do not add**. (If the label were new: add a constant to `PaymentInfoLabel` first.)
3. **Inspect DOM** (browser pane): the label is a `span` inside a `label`; the input is a sibling of the label's ancestor; ids are numeric (ignored).
4. **Build:** `//span[normalize-space()='Reference:']/ancestor::label/following-sibling::...` - anchor on text, relative structure only, no `[n]`.
5. **Validate:** 1 match with the popup open; still 1 match with the parent voucher open (the parent has a different "Reference" label? then scope to the popup window container).
6. **Place:** in `PaymentInformationPopup` (`private static final By`), text from the enum.
7. **Use:** `SeleniumUtils.sendKeys(REFERENCE, WaitType.VISIBLE, value, "PAYMENT_REFERENCE")`, then `SeleniumUtils.click(OK_BUTTON, WaitType.CLICKABLE, "PAYMENT_OK")`.
Outcome: a one-line change or none, because the framework already had the pieces. The expected answer to many screenshots is "reuse".

## What must not be copied
Hardcoded ids (`messagebox-1001-*` in `DocumentMessageBox.Loc`), `//TODO-` locators in `VoucherMainGridBase`, `Thread.sleep` in `JavascriptExecutorUtils`, inline literals.

## Source of Truth
`CreateGeneralVoucher`, `SelectDocumentPopup`, `PaymentInformationPopup`, `CommonButton`, `ExtJsUtils`, `VoucherSaveFlowSteps`, `GridColumnMenu`.

## Status
Partially Verified (snippets read from source; the worked example's step 4 xpath tail is illustrative and must be validated live).

## Last Reviewed
2026-11-19

## Known Gaps
- TODO(verify): `PaymentInformationPopup.REFERENCE` is `private`; extending it from outside requires an accessor.
- No existing example of an Inventory/Procurement tabbed form in this file.
