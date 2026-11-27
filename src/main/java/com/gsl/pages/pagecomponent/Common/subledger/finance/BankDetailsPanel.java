package com.gsl.pages.pagecomponent.Common.subledger.finance;

import com.gsl.pages.enums.master.SubLedgerFieldLabel;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.utils.Selenium.field.TextField;
import org.openqa.selenium.By;

/**
 * Statutory bank details panel (Bank Name, Account No, MICR, IFSC, RTGS, Cheque Label).
 *
 * <p>Reference: {@code docs/ui/PAGE_COMPONENT_OBJECT_GUIDE.md} section 3.
 */
public class BankDetailsPanel {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    private static final class Loc {
        private static final By BANK_NAME_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.BANK_NAME.label() + "')]]/following-sibling::div//input");
        private static final By ACCOUNT_NO_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.ACCOUNT_NO.label() + "')]]/following-sibling::div//input");
        private static final By MICR_CODE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.MICR_CODE.label() + "') or contains(normalize-space(),'MICR')]]/following-sibling::div//input");
        private static final By IFSC_CODE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.IFSC_CODE.label() + "') or contains(normalize-space(),'IFSC')]]/following-sibling::div//input");
        private static final By RTGS_CODE_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.RTGS_CODE.label() + "') or contains(normalize-space(),'RTGS')]]/following-sibling::div//input");
        private static final By CHEQUE_LABEL_BANK_INPUT = By.xpath(WINDOW_CONTAINER
                + "//label[.//span[contains(normalize-space(),'" + SubLedgerFieldLabel.CHEQUE_LABEL.label() + "')]]/following-sibling::div//input");
    }

    public BankDetailsPanel setBankDetails(String bankName, String accountNo, String ifsc) {
        TextField.set(Loc.BANK_NAME_INPUT, SubLedgerFieldLabel.BANK_NAME.label(), bankName);
        TextField.set(Loc.ACCOUNT_NO_INPUT, SubLedgerFieldLabel.ACCOUNT_NO.label(), accountNo);
        TextField.set(Loc.IFSC_CODE_INPUT, SubLedgerFieldLabel.IFSC_CODE.label(), ifsc);
        return this;
    }

    public BankDetailsPanel setMicrCode(String micr) {
        TextField.set(Loc.MICR_CODE_INPUT, SubLedgerFieldLabel.MICR_CODE.label(), micr);
        return this;
    }

    public BankDetailsPanel setRtgsCode(String rtgs) {
        TextField.set(Loc.RTGS_CODE_INPUT, SubLedgerFieldLabel.RTGS_CODE.label(), rtgs);
        return this;
    }

    public BankDetailsPanel setChequeLabel(String chequeLabel) {
        TextField.set(Loc.CHEQUE_LABEL_BANK_INPUT, SubLedgerFieldLabel.CHEQUE_LABEL.label(), chequeLabel);
        return this;
    }
}
