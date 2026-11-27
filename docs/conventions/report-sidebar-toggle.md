# Report Side-Bar Toggle Standard

Every Extent report this framework writes (main `index.html` **and** every shard report) must
carry the side-bar toggle button.

## Rule
- **Placement:** top-left of the test-detail pane — first child of `.test-view .test-content`
  (wrapped in `#gsl-sidebar-bar`), above the test title. Never in the dark `.vheader` header
  (that is only a fallback when a report has no test view).
- **Label:** `Hide side bar` while the test list is visible, `Show side bar` while hidden.
- **State:** persisted in `localStorage` key `gslSidebarHidden`.
- **Auto-hide:** clicking a test in the left list hides the side bar (wide tables get full width).
- **Single source:** `src/main/resources/report/sidebar-toggle.js` and `sidebar-toggle.css`.
  No per-report copies.

## Wiring
`ExtentReport.initReports()` (main) and `ExtentReport.createShardFile()` (shards) both inject
the CSS via `setCss(... + resource("report/sidebar-toggle.css"))` and the JS via
`setJs(resource("report/sidebar-toggle.js"))`. **Any new reporter must do the same.**

## Test case: TC-REPORT-SIDEBAR-01
| # | Step | Expected |
|---|------|----------|
| 1 | Open a run's `index.html` (e.g. a Vendor run) | Test list shown; `Hide side bar` button at top-left of the detail pane; none in the header |
| 2 | Click a test in the list | List hides, detail uses full width, button reads `Show side bar` |
| 3 | Click `Show side bar` | List returns, button reads `Hide side bar` |
| 4 | Hide it, reload the page | State is remembered (list still hidden) |
| 5 | Repeat 1–4 on one shard report under `reports/.../<module>/*.html` | Same behaviour and placement |
| 6 | Inspect the DOM | Exactly one `#gsl-sidebar-toggle` |
