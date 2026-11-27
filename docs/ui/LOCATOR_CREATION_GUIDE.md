# Locator Creation Guide (screenshot -> locator)

Use this when you are given a screenshot of a screen, tab or popup and must automate a control on it. A screenshot alone is **never** enough to write a locator: you must confirm against the live DOM. Rules for the finished locator: [LOCATOR_STANDARDS](LOCATOR_STANDARDS.md). Label text goes in enums: [ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md). A worked example is in [UI_IMPLEMENTATION_EXAMPLES](UI_IMPLEMENTATION_EXAMPLES.md#worked-example-screenshot-to-locator).

## Step 1 - Read the screenshot
- Name the control type (button, text field, combo, radio group, grid cell, checkbox column, tab, menu item, popup).
- Copy its visible label/text **exactly** (case, punctuation, trailing colon `Payment Mode:`).
- Decide which window it belongs to (list page, Add/Edit window, popup over the Add window, message box) and which existing class owns that screen.
- Search first for an existing locator or enum: `CommonButton`, `PaymentInfoLabel`, `VoucherDocumentFormLabel`, `*FieldLabel`, `*ColumnHeader`, `DocumentPopup.ButtonText`, `AppPopupLocators`, and the owning class's `Loc`. Reuse before creating.

## Step 2 - Inspect the live DOM
Tools: the built-in browser, Selenium MCP or (planned) `chrome-devtools` / `browser-use` MCP ([MCP_TOOLING_GUIDE](../ai/MCP_TOOLING_GUIDE.md)); an MCP view never replaces the uniqueness proof in step 4.
Open the screen in the built-in browser pane or the Selenium MCP (`start_browser`, `navigate`, `find_element`, `get_element_text`, `take_screenshot`), using a test environment per [CONFIGURATION_AND_ENVIRONMENTS](../execution/CONFIGURATION_AND_ENVIRONMENTS.md). Note:
- Stable ExtJS classes (`x-form-display-field`, `x-grid-cell-first`, `x-window`, `x-menu-item-text`, `x-message-box`, `winTitleType1`).
- `role` / `aria-*` / `name` attributes and how the label relates to the input (label span -> ancestor `label` -> following sibling).
- Which ids are numeric/dynamic: ignore them.
- Whether the text node is padded (ExtJS spans usually are).

## Step 3 - Build the xpath
- Anchor on the visible text with `normalize-space()`; **not** `text()=`.
- Scope to the owning container (window title, `x-window`, `x-message-box`) when the same text can exist under another open window.
- No absolute xpath. No `[1]/[2]/[3]` positional predicates unless testing shows they are required (then explain why in Javadoc).
- Parameterised locator (row by document number, field by label) -> a `String.format` template, never string concatenation of unvalidated values at many call sites.
- Prefer the existing helper over a new xpath: `selectExtJsRadio` (native click), `SeleniumUtils.fillAndVerifyCommit` / `clickBoundlistOptionAcrossPages` for combos (native; **not** `ExtJsUtils.setExtJsComboByLabel/ByName`, which drive the combo through `Ext.ComponentQuery`: see [PAGE_COMPONENT_OBJECT_GUIDE](PAGE_COMPONENT_OBJECT_GUIDE.md) 4a), `XpathUtils.getFieldValueBy(LabelEnum)`, `CommonButton.locator()/scopedLocator()`.

## Step 4 - Validate it
In the browser console (`document.evaluate(xpath, document, null, XPathResult.ORDERED_NODE_SNAPSHOT_TYPE, null).snapshotLength`) or `find_element`:
- [ ] Exactly **1** match for the intended state.
- [ ] Still 1 match with the parent form **and** the popup open (parent-aware).
- [ ] Still 1 match with another window/tab of the app open if tests run in parallel contexts.
- [ ] It targets the clickable/typeable element, not a wrapper.
- [ ] It survives a reload of the grid/store (no cached `WebElement`, re-locate each time).

## Step 5 - Place it
| Kind | Where |
|---|---|
| Label/button text shared across screens | Shared enum (`CommonButton`, `PaymentInfoLabel`, ...) |
| Label text used by one screen/popup | A small enum next to similar ones under `com.gsl.pages.enums.<Module>...` |
| Locator for one page/popup | `private static final By` in that class's nested `private static final class Loc` |
| Parameterised locator | `static final String ..._XPATH` template in `Loc`, built with `String.format` at the use site |
| Context-specific popup button | The popup's own `ButtonText`/`Loc` (see the `CommonButton` Javadoc: do not duplicate) |

Add Javadoc: what the control is, which screen, the DOM evidence (class or attribute relied on), and the date/environment where it was verified.

## Step 6 - Interact through the framework
`SeleniumUtils.click(by, WaitType.CLICKABLE, "ELEMENT_LOG_LABEL")`, `SeleniumUtils.sendKeys(...)`, `ActionUtils`, `ExtJsUtils`. Never call `driver.findElement(...).click()` directly in a page. Waits and mask handling follow [WAIT_AND_SYNCHRONIZATION](WAIT_AND_SYNCHRONIZATION.md). Drive the UI natively; do not mutate state with `Ext.*` JavaScript injection.

## Step 7 - Anti-pattern checklist (reject your own work if any is true)
- [ ] Copied a recorder/DevTools "Copy XPath" result unchanged.
- [ ] Used a numeric/dynamic id (`ext-gen...`, `...-1021-...`).
- [ ] Used an unscoped locator for a button that exists in both a popup and its parent.
- [ ] Left a `//TODO-...` placeholder in an executed path.
- [ ] Put label text inline instead of in an enum or `Loc`.
- [ ] Raised a timeout instead of finding why the element was late (record diagnostics instead).
- [ ] Added `Thread.sleep`.
- [ ] Hardcoded a locator for a value that should come from test data (row by index).

## If you only have a screenshot and no environment access
Stop and report: list the controls identified, the proposed label texts, and mark every locator `TODO(verify)`; do not commit unverified locators as working.

## Source of Truth
`CommonButton`, `PaymentInformationPopup`, `SelectDocumentPopup.Loc`, `XpathUtils`, `ExtJsUtils`, `docs/conventions/utility-layering.md`; project feedback notes (no positional index, native UI over ExtJS injection, diagnostics not timeouts).

## Status
Verified (procedure) / Needs Review (validation snippet not executed in this pass).

## Last Reviewed
2026-11-19

## Known Gaps
- The validation one-liner has not been exercised against the live app in this documentation pass.
- No shared helper exists yet for counting xpath matches; consider adding one to `com.gsl.utils.Selenium` (generic mechanics).
