# Wait and Synchronization

## 1. Principles
1. Wait on a **condition** (clickable, mask gone, grid loaded), never a fixed time.
2. **Never raise a timeout or threshold to silence a warning.** Find the cause or fix the detection logic. When a flake occurs, capture page state (diagnostics) and root-cause it.
3. Timeouts and polling come from `WaitConfig`, not literals in code. Defaults (`wait.properties`): pageload 30s, componentready 20s, interaction 10s, short 3s, popup 30s.
4. No new `Thread.sleep`. 61 legacy occurrences exist (29 in `JavascriptExecutorUtils`); do not copy them. Where a pause is unavoidable use a config-driven value (as `SelectDocumentPopup` does with `selectDocGridLoadBufferMs`).

## 2. Building blocks (`com.gsl.utils.Selenium.WaitUtils`, `WaitConfig`)
| Need | Use |
|---|---|
| Generic explicit wait | `webDriverWait(...)`, `fluentWaitBuilder()` (200 ms polling), `untilClickable/Present/Visible/Invisible` |
| ExtJS app ready | `waitForExtJsApp`, `JavascriptExecutorUtils.waitForExtJS()` (Ext ready + Ajax idle + store loading; about 196 call sites) |
| Loading mask | `waitForExtMask`, `waitForExtMaskBestEffort`, `waitForPostSaveMask`, `waitForClickOverlay`, `waitForSplashScreenClear` |
| Click that survives overlays | `extSafeClick`, scrollIntoView retry |
| Popup readiness | `PopupHandler.detectPopup()` (FluentWait on message box) |
| Grid readiness / scroll end | Re-confirmed no-progress check in `VoucherMainGridBase` and `SelectDocumentPopup` (`selectdoc.*` keys) |

## 3. Mask detection (do not break)
`.x-mask` / `.x-mask-msg` elements remain in the DOM at near-zero opacity after a fade-out. `WaitUtils.isGenuineMaskVisible()` therefore uses opacity/visibility and a `document.elementFromPoint()` topmost check. This removed repeated `LoaderStillInProgressException` false positives at login and on Add-voucher forms (run 20260822_144031 had none). If it recurs a third time, suspect real application slowness, not the detector.

## 4. Presence vs visibility vs clickable
- `PRESENCE`: element exists (hidden OK) - reading attributes.
- `VISIBLE`: displayed - reading text.
- `CLICKABLE`: displayed and enabled - clicks. Use `WaitType` in `SeleniumUtils` calls.
- After an action that reloads a store, wait for the mask, then **re-locate**; never reuse a `WebElement` (stale elements).

## 5. Retries
- Retry only for known transient conditions (stale element, click intercepted by mask) with a bounded count from config.
- API retries are transport-only (status 0 or 5xx), never on 4xx.
- Test-level retry is off by default (`retry.max.count=0`).

## 6. Known open issue
Pageheader-toolbar `TimeoutException` after Finance/Inventory/Procurement side-menu clicks (since 2026-08-09). Diagnostic logging in `NavigationUtils.verifyAndRecordPage()` is in place; hypotheses: stale duplicate span, stale nav cache, genuine slowness. Do not "fix" it by lengthening the wait.

## 6a. JavaScript in waits: passive only
`JavascriptExecutorUtils.waitForExtJS()` (Ext readiness, `Ext.Ajax.isLoading`, mask/store-loading state) and `waitForPageLoad()` (`document.readyState`) only **observe**, so they are the allowed way to synchronise after a native click such as a tab or combo selection. They must never be used to change state. Everything that sets a value or activates a control is a native click/keys action followed by a read-back ([PAGE_COMPONENT_OBJECT_GUIDE](PAGE_COMPONENT_OBJECT_GUIDE.md) 4a). Prefer DOM-based confirmation where it exists (tab `x-tab-active`, boundlist visible/hidden, `.x-mask` gone).

## 7. Cold start
Recurring skipped tests were a page-load timeout never applied (`get()` hit the 180 s read timeout). The page-load timeout is now applied and `webdriver.command.readtimeout.seconds=180` is documented in `execution.properties`.

## Source of Truth
`WaitUtils`, `WaitConfig`, `JavascriptExecutorUtils`, `config/wait.properties`, `config/execution.properties`, `SelectDocumentPopup`, `NavigationUtils`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
- TODO(verify): whether ExtJS Ajax-idle polling parameters (`maskPollMaxRetries`, `maskPollSeconds`) are the only extra-polling knobs.
- Open nav pageheader timeout root cause.
