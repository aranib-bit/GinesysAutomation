package com.gsl.pages.pagecomponent.Common.attachment;

import com.gsl.attachment.flow.AttachmentUi;
import com.gsl.driver.DriverManager;
import com.gsl.driver.SessionDownloadDirectory;
import com.gsl.enums.WaitType;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.utils.Selenium.WaitUtils;
import com.gsl.utils.io.DownloadUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Generic Ginesys document "Upload File" attachment panel (paperclip in the window header).
 * Locators confirmed live on AP Voucher Add (clone-staging, 2026-11-27):
 * <ul>
 *   <li>header paperclip: {@code a.sidebtncolor} whose icon span style references {@code attachment.png};
 *       its inner text is the attachment count;</li>
 *   <li>popup titled "Upload File" containing a hidden {@code input[type=file][name=fileName]}
 *       (file dialog {@code accept} excludes TXT/CSV; sendKeys bypasses the dialog);</li>
 *   <li>rows: first cell carries {@code data-qtip=<file name>}; row actions are anchors holding an
 *       {@code i.mdi-download} / {@code i.mdi-delete} icon;</li>
 *   <li>files are staged client-side until the document is saved; delete before save has no confirm.</li>
 * </ul>
 * Knows nothing about vouchers: the owning page passes the window-scope XPath. Composition only.
 */
public class AttachmentPanel implements AttachmentUi {

    private static final int ROW_TIMEOUT_SECONDS = 20;
    private static final int DOWNLOAD_TIMEOUT_SECONDS = 30;

    /** The whole floating window (title + Browse + file grid + footer buttons); innermost match only.
     *  An earlier root (nearest ancestor holding the input) was too narrow: it excluded the grid and
     *  footer, so rows were never found (live evidence 2026-11-27: popupText was only 'Upload File Browse'). */
    private static final String POPUP_ROOT = "//div[contains(@class,'gsl_TitlePnlType1') "
            + "and normalize-space()='Upload File']/ancestor::div[.//input[@type='file']"
            + " and .//a[contains(@class,'gsl_footerLightBtn')]][1]";

    private final By headerButton;
    private final By countText;

    /** @param windowScopeXpath XPath of the owning document window (may be a union). */
    public AttachmentPanel(String windowScopeXpath) {
        String btn = "(" + windowScopeXpath + ")//a[contains(@class,'sidebtncolor')]"
                + "[.//span[contains(@style,'attachment.png')]]";
        this.headerButton = By.xpath(btn);
        this.countText = By.xpath(btn + "//span[contains(@class,'x-btn-inner')]");
    }

    // ---------------------------------------------------------------- panel open/close

    public void open() {
        if (popupRoot() != null) {
            return;
        }
        ReportLogger.uiAction("Opening attachment panel");
        // Not SeleniumUtils.click(By,...): its post-click loader wait can never succeed here because the
        // Upload File window is modal and keeps its own x-mask up while open (live run 2026-11-27: two
        // 100s mask waits per upload). The popup appearing (below) is the real completion signal.
        com.gsl.utils.Selenium.JavascriptExecutorUtils.waitForExtJS();
        SeleniumUtils.clickWithOverlayRetry(
                WaitUtils.webDriverWait().until(
                        org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable(headerButton)),
                "Attachment (paperclip)");
        ReportLogger.uiAction("Attachment (paperclip) is clicked successfully");
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(ROW_TIMEOUT_SECONDS))
                .until(d -> popupRoot() != null);
    }

    public void close() {
        WebElement root = popupRoot();
        if (root == null) {
            return;
        }
        root.findElement(By.xpath(".//a[contains(@class,'gsl_footerLightBtn')][.//span[normalize-space()='Close']]"
                + " | .//a[contains(@class,'gsl_footerLightBtn')][normalize-space()='Close']")).click();
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(ROW_TIMEOUT_SECONDS))
                .until(d -> popupRoot() == null);
    }

    /** Count shown on the paperclip (the application's own attachment counter). */
    public int attachmentCount() {
        String t = SeleniumUtils.getText(countText, "Attachment count").trim();
        return t.isEmpty() ? 0 : Integer.parseInt(t);
    }

    // ---------------------------------------------------------------- AttachmentUi

    @Override
    public void uploadFile(Path file) {
        open();
        WebElement input = popupRoot().findElement(By.xpath(".//input[@type='file']"));
        int inputCount = popupRoot().findElements(By.xpath(".//input[@type='file']")).size();
        input.sendKeys(file.toAbsolutePath().toString());
        String name = file.getFileName().toString();
        // Evidence for the "row never appears" case: what the input held right after sendKeys.
        String immediate = "n/a";
        try {
            immediate = String.valueOf(((org.openqa.selenium.JavascriptExecutor) DriverManager.getDriver())
                    .executeScript("return arguments[0].files ? arguments[0].files.length + '|' + arguments[0].value : 'nofiles';", input));
        } catch (RuntimeException ignored) {
            // diagnostics only
        }
        ReportLogger.uiAction("[attach-diag] fileInputs={} afterSendKeys(files|value)={}", inputCount, immediate);
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(ROW_TIMEOUT_SECONDS))
                    .until(d -> listAttachmentNames().contains(name));
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new IllegalStateException("Attachment '" + name + "' never appeared in the upload list. "
                    + diagnostics(input), e);
        }
        // No loader wait: the modal Upload File window's own mask is legitimately visible while it is open.
        ReportLogger.uiAction("Attachment {} listed in upload panel", name);
    }

    @Override
    public List<String> listAttachmentNames() {
        open();
        List<String> names = new ArrayList<>();
        for (WebElement td : popupRoot().findElements(
                By.xpath(".//tr[contains(@class,'x-grid-row')]/td[contains(@class,'x-grid-cell-first')][@data-qtip]"))) {
            names.add(td.getAttribute("data-qtip"));
        }
        return names;
    }

    @Override
    public Path downloadAttachment(String fileName) {
        return downloadAttachment(fileName, 0);
    }

    /**
     * Downloads the {@code index}-th row (0-based, top to bottom) that carries this file name. Several rows may share a name (the
     * application allows the same name more than once); the file that lands is the one that was NOT in the folder before the click.
     */
    public Path downloadAttachment(String fileName, int index) {
        open();
        Path dir = SessionDownloadDirectory.current();
        java.util.Set<String> before = DownloadUtils.snapshot(dir);
        rowAction(fileName, "mdi-download", index).click();
        String stem = fileName.contains(".") ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
        stem = stem.substring(stem.lastIndexOf('/') + 1);
        try {
            return DownloadUtils.waitForNewDownload(dir, stem, before, DOWNLOAD_TIMEOUT_SECONDS);
        } catch (IllegalStateException noFile) {
            // The application may have answered with an error dialog instead of a file: report its text and clear it so the window stays usable.
            String dialog = dismissAppDialog();
            throw new IllegalStateException(noFile.getMessage() + (dialog == null ? "" : "; the application showed: " + dialog), noFile);
        }
    }

    /** Text of the application dialog (message box) currently shown, after closing it; null when there is none. */
    public String dismissAppDialog() {
        for (WebElement box : DriverManager.getDriver().findElements(By.xpath("//div[contains(@class,'x-message-box') or contains(@class,'x-window')]"
                + "[not(contains(@style,'display: none'))][.//a[contains(@class,'x-btn')]][.//*[contains(@class,'x-message-box-')]]"))) {
            try {
                if (!box.isDisplayed()) continue;
                String text = box.getText().replace('\n', ' ').trim();
                for (WebElement b : box.findElements(By.xpath(".//a[contains(@class,'x-btn')][.//span[normalize-space()='OK' or normalize-space()='Yes'"
                        + " or normalize-space()='Close' or normalize-space()='Ok']]"))) {
                    if (b.isDisplayed()) {
                        b.click();
                        return text;
                    }
                }
                return text;
            } catch (org.openqa.selenium.StaleElementReferenceException gone) {
                // dialog already closed
            }
        }
        return null;
    }

    /** How many rows in the panel carry this file name. */
    public int rowCount(String fileName) {
        open();
        return popupRoot().findElements(By.xpath(".//tr[contains(@class,'x-grid-row')][td[@data-qtip=" + xpathLiteral(fileName) + "]]")).size();
    }

    /** Removes the {@code index}-th (0-based) row with this file name; the list must then hold one row fewer of that name. */
    public void deleteAttachment(String fileName, int index) {
        open();
        int before = rowCount(fileName);
        rowAction(fileName, "mdi-delete", index).click();
        confirmIfAsked();
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(ROW_TIMEOUT_SECONDS)).until(d -> rowCount(fileName) == before - 1);
    }

    @Override
    public void deleteAttachment(String fileName) {
        open();
        rowAction(fileName, "mdi-delete").click();
        confirmIfAsked();
        new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(ROW_TIMEOUT_SECONDS))
                .until(d -> !listAttachmentNames().contains(fileName));
    }

    /** Text of the grid row for the file (name, size, ... as the application shows it), or null when no such row. Used to see a row change. */
    public String rowText(String fileName) {
        open();
        List<WebElement> rows = popupRoot().findElements(By.xpath(".//tr[contains(@class,'x-grid-row')][td[@data-qtip="
                + xpathLiteral(fileName) + "]]"));
        return rows.isEmpty() ? null : rows.get(0).getText().replace('\n', ' ').trim();
    }

    /**
     * Uploads a file whose name is already listed. The application allows the same name more than once and shows it as an additional row
     * (live run 2026-11-28), so this waits until the number of rows with that name has grown by one.
     * @return the number of rows with that name after the upload.
     */
    public int uploadSameNameAgain(Path file) {
        open();
        String name = file.getFileName().toString();
        int before = rowCount(name);
        popupRoot().findElement(By.xpath(".//input[@type='file']")).sendKeys(file.toAbsolutePath().toString());
        try {
            new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(ROW_TIMEOUT_SECONDS)).until(d -> rowCount(name) > before);
        } catch (org.openqa.selenium.TimeoutException e) {
            ReportLogger.uiAction("[attach-diag] same-name upload: rows with this name stayed at {} (before={})", rowCount(name), before);
        }
        return rowCount(name);
    }

    /** After deleting a SAVED attachment the application may ask for confirmation: accept it when a message box shows (no-op otherwise). */
    private void confirmIfAsked() {
        try {
            WebElement yes = new WebDriverWait(DriverManager.getDriver(), Duration.ofSeconds(2)).until(d -> {
                for (WebElement b : d.findElements(By.xpath("//div[contains(@class,'x-message-box')]"
                        + "//a[contains(@class,'x-btn')][.//span[normalize-space()='Yes' or normalize-space()='OK']]"))) {
                    if (b.isDisplayed()) return b;
                }
                return null;
            });
            ReportLogger.uiAction("Confirming attachment delete");
            yes.click();
        } catch (org.openqa.selenium.TimeoutException noConfirm) {
            // unsaved attachments are removed without a confirmation
        }
    }

    // ---------------------------------------------------------------- internals

    private WebElement rowAction(String fileName, String iconClass) {
        return rowAction(fileName, iconClass, 0);
    }

    private WebElement rowAction(String fileName, String iconClass, int index) {
        String literal = xpathLiteral(fileName);
        List<WebElement> all = popupRoot().findElements(By.xpath(".//tr[contains(@class,'x-grid-row')][td[@data-qtip=" + literal + "]]"
                + "//a[.//i[contains(@class,'" + iconClass + "')]]"));
        if (index >= all.size()) {
            throw new IllegalStateException("Attachment row #" + index + " of '" + fileName + "' not found (" + all.size() + " row(s) with that name)");
        }
        return all.get(index);
    }

    /** Page state captured when an upload does not show up (diagnose, never lengthen a timeout). */
    private String diagnostics(WebElement input) {
        StringBuilder sb = new StringBuilder("[diag]");
        try {
            WebElement root = popupRoot();
            sb.append(" popupOpen=").append(root != null);
            if (root != null) {
                sb.append(" popupText='").append(root.getText().replace('\n', ' ')).append('\'');
            }
            if (root != null) {
                String html = root.getAttribute("outerHTML");
                sb.append(" popupHtml='").append(html == null ? "" : html.substring(0, Math.min(1800, html.length()))
                        .replace('\n', ' ')).append('\'');
            }
            try {
                for (org.openqa.selenium.logging.LogEntry le : DriverManager.getDriver().manage().logs()
                        .get(org.openqa.selenium.logging.LogType.BROWSER)) {
                    sb.append(" console[").append(le.getLevel()).append("]='")
                      .append(le.getMessage(), 0, Math.min(200, le.getMessage().length())).append('\'');
                }
            } catch (RuntimeException ignored) {
                // browser log not available on this driver
            }
            sb.append(" inputFiles=").append(DriverManager.getDriver() instanceof org.openqa.selenium.JavascriptExecutor js
                    ? js.executeScript("return arguments[0].files ? arguments[0].files.length : -1;", input) : "n/a");
            for (WebElement m : DriverManager.getDriver().findElements(
                    By.xpath("//div[contains(@class,'x-message-box') or contains(@class,'x-window')][not(contains(@style,'display: none'))]"
                            + "[.//*[contains(@class,'x-window-header-title') or contains(@class,'x-title-text')]]"))) {
                if (m.isDisplayed()) {
                    sb.append(" visibleWindow='").append(m.getText().replace('\n', ' '), 0,
                            Math.min(160, m.getText().length())).append('\'');
                }
            }
        } catch (RuntimeException ex) {
            sb.append(" (diagnostics failed: ").append(ex.getClass().getSimpleName()).append(')');
        }
        return sb.toString();
    }

    /** First displayed "Upload File" popup (other windows may hold a hidden copy). */
    private WebElement popupRoot() {
        for (WebElement e : DriverManager.getDriver().findElements(By.xpath(POPUP_ROOT))) {
            try {
                if (e.isDisplayed()) {
                    return e;
                }
            } catch (org.openqa.selenium.StaleElementReferenceException gone) {
                // ExtJS re-rendered/destroyed the window between the find and the check (live headless run,
                // FIN-AP-ADD-ADV-02): that candidate no longer exists, so it is simply not an open popup.
            }
        }
        return null;
    }

    private static String xpathLiteral(String s) {
        return s.contains("'") ? "concat('" + s.replace("'", "',\"'\",'") + "')" : "'" + s + "'";
    }
}
