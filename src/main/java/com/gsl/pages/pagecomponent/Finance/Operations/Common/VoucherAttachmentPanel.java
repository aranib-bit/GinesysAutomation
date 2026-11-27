package com.gsl.pages.pagecomponent.Finance.Operations.Common;

import com.gsl.driver.DriverManager;
import com.gsl.enums.VoucherDomain;
import com.gsl.pages.pagecomponent.Common.attachment.AttachmentPanel;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * Voucher flavour of {@link AttachmentPanel}: scopes the paperclip to the AP/AR/GV Add or Edit
 * window via the same {@code winTitleType1} title text {@link VoucherFooterBase} uses.
 */
public class VoucherAttachmentPanel extends AttachmentPanel {

    private final String editWindowScope;

    public VoucherAttachmentPanel(VoucherDomain domain) {
        super(windowScope(domain.getAddFormHeader()) + " | " + windowScope(domain.getEditFormHeader()));
        this.editWindowScope = windowScope(domain.getEditFormHeader());
    }

    /** True when the voucher window that owns this panel is the Edit window (false for Add). */
    public boolean isEditWindow() {
        for (WebElement w : DriverManager.getDriver().findElements(By.xpath(editWindowScope))) {
            try {
                if (w.isDisplayed()) return true;
            } catch (org.openqa.selenium.StaleElementReferenceException gone) {
                // window re-rendered: not this one
            }
        }
        return false;
    }

    private static String windowScope(String title) {
        return "//div[contains(@class,'winTitleType1') and normalize-space()='" + title + "']"
                + "/ancestor::div[contains(@class,'x-window')][1]";
    }
}
