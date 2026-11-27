package com.gsl.pages.pagecomponent.Common.subledger.general;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.Combo;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Common classification and general settings panel across all Sub-Ledger masters:
 * Class Name, AR Ledger, Transporter Name, Remarks.
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 3 and 5.2.
 */
public class ClassificationPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By CLASS_NAME_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CLASS_NAME.label() + "')]]/following-sibling::div//input");
        private static final By AR_LEDGER_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.AR_LEDGER.label() + "') or contains(normalize-space(),'AR/AP Ledger') or contains(normalize-space(),'Ledger')]]/following-sibling::div//input");
        private static final By TRANSPORTER_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.TRANSPORTER_NAME.label() + "')]]/following-sibling::div//input");
        private static final By REMARKS_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.REMARKS.label() + "')]]/following-sibling::div//input | "
                + WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.REMARKS.label() + "')]]/following-sibling::div//textarea");
    }

    public ClassificationPanel selectClassName(String className) {
        Combo.select(Loc.CLASS_NAME_INPUT, SubLedgerFieldLabel.CLASS_NAME.label(), className);
        return this;
    }

    public ClassificationPanel selectArLedger(String arLedger) {
        Combo.select(Loc.AR_LEDGER_INPUT, SubLedgerFieldLabel.AR_LEDGER.label(), arLedger);
        return this;
    }

    public ClassificationPanel selectTransporter(String transporter) {
        Combo.select(Loc.TRANSPORTER_INPUT, SubLedgerFieldLabel.TRANSPORTER_NAME.label(), transporter);
        return this;
    }

    public ClassificationPanel setRemarks(String remarks) {
        TextField.set(Loc.REMARKS_INPUT, SubLedgerFieldLabel.REMARKS.label(), remarks);
        return this;
    }
}
