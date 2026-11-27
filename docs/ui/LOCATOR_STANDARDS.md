# Locator Standards

Rules for what a locator may look like. The procedure for creating one is in [LOCATOR_CREATION_GUIDE](LOCATOR_CREATION_GUIDE.md); hardcoded label text lives in enums ([ENUM_AND_LABEL_STANDARDS](ENUM_AND_LABEL_STANDARDS.md)).

## 1. What the codebase actually does
- About 401 `By` usages under `com.gsl.pages`: 384 `By.xpath`, 17 `By.id`, 2 `By.name`. **No `By.cssSelector`, no `PageFactory`, no `@FindBy`.** Stay consistent: use xpath.
- Locators are `private static final By` constants (or `String.format` templates) in a nested `Loc` class of the owning page, e.g. `SelectDocumentPopup.Loc.CHECKBOX_EXTJS_XPATH`.
- Javadoc on a locator records the live-DOM evidence and why the shape was chosen. Keep doing this.

## 2. Preference order (ExtJS ERP)
1. Visible label/button text with `normalize-space()` (`//span[normalize-space()='Save']`), scoped to the owning window/popup container.
2. Stable ExtJS semantic classes: `x-form-display-field`, `x-grid-cell-first`, `x-grid-checkcolumn`, `x-window`, `x-menu-item-text`, `x-message-box`, `winTitleType1`, `aria-disabled`.
3. `role`/`aria-*` attributes, `name`, and relative structure from a label (`following-sibling`, `ancestor::tr`).
4. `data-testid` if the app ever adds them (none observed).

## 3. Prohibited or discouraged
| Pattern | Why | Notes |
|---|---|---|
| Numeric/dynamic ExtJS ids (`ext-gen1234`, `combo-1021-inputEl`) | Change every session | `DocumentMessageBox.Loc` still uses `messagebox-1001-*` ids (legacy; do not copy) |
| Absolute xpath (`/html/body/div[3]/...`) | Breaks on any layout change | |
| Positional predicates `[1]`, `[2]`, `[3]` | Project rule: avoid unless testing proves they are needed | If unavoidable, justify in Javadoc with the evidence |
| `text()='X'` on ExtJS spans | ExtJS pads spans; `text()=` failed for the SELECT button | Use `normalize-space()` |
| Styling classes that change (`x-btn-inner-default-small`) | Theme changes | |
| Broad matches (`//*[contains(text(),'Save')]`) | Hits several elements | |
| Hardcoded row indexes | Rows reorder | Find the row by document number/value |
| Locators copied from a recorder without understanding | Fragile | Re-derive per the guide |
| Unscoped locators when a popup sits over a form | Clicks the wrong control (GV `VoucherFooterBase.SAVEBUTTON` incident) | Scope to the open window |

## 4. ExtJS patterns (verified shapes)
| Element | Shape |
|---|---|
| Button | `//span[normalize-space()='<label>']` (`CommonButton.locator()`) or scoped `container + "//span[normalize-space()='...']"` |
| Form field by label | `//span[normalize-space()='Payment Mode:']/ancestor::label` then relative input |
| Grid row checkbox by doc no | `//div[normalize-space()='%s']/ancestor::tr//td[contains(@class,'x-grid-cell-first')]//div[contains(@class,'x-grid-checkcolumn')]` |
| Display-only value | `//label[.//span[normalize-space(text())='%s']]/following-sibling::div//div[contains(@class,'x-form-display-field')]` (`XpathUtils`) |
| Message box | `AppPopupLocators.MESSAGEBOX_CONTAINER` via `PopupHandler` |
| Loading mask | `.x-mask` / `.x-mask-msg`, evaluated with an opacity/visibility-aware check in `WaitUtils` (never a plain `isDisplayed`) |
| Combo | Use `ExtJsUtils.setExtJsComboByLabel(fieldLabel, displayValue)` rather than a hand-built xpath |
| Radio group | `ExtJsUtils.selectExtJsRadio(RadioFieldLabel, option)` |

Other ExtJS areas to document per page when they are touched: toolbar buttons, date pickers, tabs, scrollable document popups, grid selection, DOM replacement/stale elements (re-locate after every store reload; do not cache `WebElement`).

## 5. Placeholder locators
`//TODO-...` strings must never ship in a path a test executes. If you find one in `VoucherMainGridBase`, replace it using the guide and remove the TODO.

## Source of Truth
`com.gsl.pages.**.Loc` classes, `com.gsl.utils.Selenium.XpathUtils`, `ExtJsUtils`, `CommonButton`, `PaymentInformationPopup`, `SelectDocumentPopup`, `DocumentMessageBox`.

## Status
Partially Verified (counts from a grep on 2026-11-19; shapes read from real classes).

## Last Reviewed
2026-11-19

## Known Gaps
- Per-control ExtJS patterns for date pickers, tabs and tree controls are not yet individually documented.
- TODO(verify): whether `AppPopupLocators` is the only place message-box ids are centralised.
