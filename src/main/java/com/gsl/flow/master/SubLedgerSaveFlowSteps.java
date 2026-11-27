package com.gsl.flow.master;

import com.gsl.enums.LogCategory;
import com.gsl.pages.Common.DocumentMessageBox;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.reports.StepSummaryBuffer;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.Selenium.ExtJsUtils;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.validation.CombinedValidationError;
import com.gsl.validation.ui.UiFailureCollector;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Reusable multi-step flow coordinator for filling, saving, and verifying
 * Sub-Ledger Add/Edit windows.
 * Parallels {@code VoucherSaveFlowSteps} for Finance vouchers.
 */
public final class SubLedgerSaveFlowSteps {

    private SubLedgerSaveFlowSteps() {
    }

    /** Step "Fill Header Information": ID, Name, Alias. */
    public static void fillHeader(SubLedgerMasterWindow page, SubLedgerData data) {
        StepExecutor.step("Fill Header (ID/Name/Alias)", () -> {
            ReportLogger.info(LogCategory.UI_ACTION, "Setting " + page.getDomain().getIdFieldLabel()
                    + ": " + data.getSubLedgerId() + ", Name: " + data.getSubLedgerName());
            page.setSubLedgerId(data.getSubLedgerId());
            page.setName(data.getSubLedgerName());
            if (data.getAlias() != null && !data.getAlias().isBlank()
                    && page.getDomain() != com.gsl.enums.SubLedgerDomain.SUB_LEDGER_OTHER
                    && page.getDomain() != com.gsl.enums.SubLedgerDomain.SUB_LEDGER_EMPLOYEE) {
                page.setAlias(data.getAlias());
            }
            StepSummaryBuffer
                    .record("Header filled: ID=" + data.getSubLedgerId() + ", Name=" + data.getSubLedgerName());
        });
    }

    /** Step "Fill General Tab": Info, Class, AR/AP Ledger, Billing, Shipping. */
    public static void fillGeneralTab(SubLedgerMasterWindow page, SubLedgerData data) {
        StepExecutor.step("Fill General Tab", () -> {
            var generalTab = page.generalTab();

            // General Info / Attributes
            if (data.getProductType() != null && !data.getProductType().isBlank()) {
                generalTab.setProductType(data.getProductType());
            }
            if (data.getBrandName() != null && !data.getBrandName().isBlank()) {
                generalTab.setBrandName(data.getBrandName());
            }
            if (data.getDirectorOwnerName() != null && !data.getDirectorOwnerName().isBlank()) {
                generalTab.setDirectorOwnerName(data.getDirectorOwnerName());
            }

            // General Info / Class & Settings
            if (data.getClassName() != null && !data.getClassName().isBlank()) {
                generalTab.selectClassName(data.getClassName());
            }
            if (data.getArApLedger() != null && !data.getArApLedger().isBlank()) {
                generalTab.selectArApLedger(data.getArApLedger());
            }
            if (data.getTransporterName() != null && !data.getTransporterName().isBlank()) {
                generalTab.setTransporterName(data.getTransporterName());
            }
            if (data.getRemarks() != null && !data.getRemarks().isBlank()) {
                generalTab.setRemarks(data.getRemarks());
            }

            // Domain-specific General Tab fields (Customer / Channel / SubLedgerOther / SubLedgerEmployee)
            var domain = page.getDomain();
            if (data instanceof com.gsl.testdata.dto.MergedSalesChannelData ch) {
                generalTab.setIsMarketplace(ch.isMarketplace());
                if (ch.getMarketplaceChannelCode() != null && !ch.getMarketplaceChannelCode().isBlank()) {
                    generalTab.generalSettings().setMarketplaceChannelCode(ch.getMarketplaceChannelCode());
                }
                generalTab.generalSettings().setRecalculateTax(ch.isRecalculateTax());
                generalTab.generalSettings().setAllowAutoGstDocNumber(ch.isAllowAutoGstDocNumber());
            } else if (data instanceof com.gsl.testdata.dto.MergedSalesCustomerData cust) {
                if (cust.getModeOfOperations() != null && !cust.getModeOfOperations().isBlank()) {
                    generalTab.generalSettings().selectModeOfOperations(cust.getModeOfOperations());
                }
            } else if (data instanceof com.gsl.testdata.dto.MergedSubLedgerOtherData slo) {
                if (slo.getChequeLabel() != null && !slo.getChequeLabel().isBlank()) {
                    generalTab.generalSettings().setChequeLabel(slo.getChequeLabel());
                }
                if (slo.getMarketplaceChannelCode() != null && !slo.getMarketplaceChannelCode().isBlank()) {
                    generalTab.generalSettings().setMarketplaceChannelCode(slo.getMarketplaceChannelCode());
                }
            } else if (data instanceof com.gsl.testdata.dto.MergedSubLedgerEmployeeData sle) {
                if (sle.getChequeLabel() != null && !sle.getChequeLabel().isBlank()) {
                    generalTab.generalSettings().setChequeLabel(sle.getChequeLabel());
                }
            }

            // General Tab Statutory (Sub Ledger - Others & Employees host PAN/GST directly on General Tab)
            if (!domain.layout().hasFinanceSubTab(com.gsl.enums.FinanceSubTab.STATUTORY)) {
                if (data.getPanNo() != null && !data.getPanNo().isBlank()) {
                    generalTab.generalSettings().setPanDetails(data.isPanAvailable(), data.getPanNo());
                }
                if (data.getGstCategory() != null && !data.getGstCategory().isBlank()) {
                    generalTab.generalSettings().selectGstCategory(data.getGstCategory());
                }
                if (data.getGstinNo() != null && !data.getGstinNo().isBlank()
                        && !"Unregistered".equalsIgnoreCase(data.getGstCategory())) {
                    generalTab.generalSettings().setGstin(data.getGstinNo());
                }
                if (data.getGstState() != null && !data.getGstState().isBlank()) {
                    generalTab.generalSettings().selectGstState(data.getGstState());
                }
            }

            // Billing Details
            var billing = generalTab.billingDetails();
            if (data.getContactPerson() != null && !data.getContactPerson().isBlank()) {
                billing.setContactPerson(data.getContactPerson());
            }
            if (data.getMobileNo() != null && !data.getMobileNo().isBlank()) {
                billing.setMobileNo(data.getMobileNo());
            }
            if (data.getOfficeNo1() != null && !data.getOfficeNo1().isBlank()) {
                billing.setOfficeNo1(data.getOfficeNo1());
            }
            if (data.getOfficeNo2() != null && !data.getOfficeNo2().isBlank()) {
                billing.setOfficeNo2(data.getOfficeNo2());
            }
            if (data.getOfficeNo3() != null && !data.getOfficeNo3().isBlank()) {
                billing.setOfficeNo3(data.getOfficeNo3());
            }
            if (data.getResidenceNo() != null && !data.getResidenceNo().isBlank()) {
                billing.setResidenceNo(data.getResidenceNo());
            }
            if (data.getFaxNo() != null && !data.getFaxNo().isBlank()) {
                billing.setFaxNo(data.getFaxNo());
            }
            if (data.getAddress() != null && !data.getAddress().isBlank()) {
                billing.setAddress(data.getAddress());
            }
            if (data.getCity() != null && !data.getCity().isBlank()) {
                billing.selectCity(data.getCity());
            }
            if (data.getDistrict() != null && !data.getDistrict().isBlank()) {
                billing.setDistrict(data.getDistrict());
            }
            if (data.getPincode() != null && !data.getPincode().isBlank()) {
                billing.setPinCode(data.getPincode());
            }
            if (data.getEmail() != null && !data.getEmail().isBlank()) {
                billing.setEmail(data.getEmail());
            }
            if (data.getAlternativeEmail() != null && !data.getAlternativeEmail().isBlank()) {
                billing.setAlternativeEmail(data.getAlternativeEmail());
            }
            if (data.getWebsite() != null && !data.getWebsite().isBlank()) {
                billing.setWebsite(data.getWebsite());
            }

            // Shipping Details (only on domains with separate Billing / Shipping sub-tabs)
            if (data.isShippingSameAsBilling()
                    && domain != com.gsl.enums.SubLedgerDomain.CUSTOMER
                    && domain != com.gsl.enums.SubLedgerDomain.CHANNEL) {
                generalTab.setShippingSameAsBilling(true);
            }

            StepSummaryBuffer.record("General Tab filled ("
                    + "Class=" + nonNull(data.getClassName())
                    + ", AR/AP Ledger=" + nonNull(data.getArApLedger())
                    + (data.getTransporterName() != null ? ", Transporter=" + data.getTransporterName() : "")
                    + ", Contact=" + nonNull(data.getContactPerson())
                    + ", City=" + nonNull(data.getCity())
                    + ", ShippingSameAsBilling=" + data.isShippingSameAsBilling()
                    + ")");
        });
    }

    /** Step "Fill Finance Tab": Statutory, Bank, Ledgers, TDS. */
    public static void fillFinanceTab(SubLedgerMasterWindow page, SubLedgerData data) {
        StepExecutor.step("Fill Finance Tab", () -> {
            var financeTab = page.financeTab();
            var layout = page.getDomain().layout();

            // Statutory Registration Numbers & Bank Details (Vendor, Customer, Channel)
            if (layout.hasFinanceSubTab(com.gsl.enums.FinanceSubTab.STATUTORY)) {
                var statutory = financeTab.statutory();
                if (data.getPanNo() != null && !data.getPanNo().isBlank()) {
                    statutory.setPanDetails(data.isPanAvailable(), data.getPanNo());
                }
                if (data.getGstCategory() != null && !data.getGstCategory().isBlank()) {
                    statutory.selectGstCategory(data.getGstCategory());
                }
                if (data.getGstinNo() != null && !data.getGstinNo().isBlank()
                        && !"Unregistered".equalsIgnoreCase(data.getGstCategory())) {
                    statutory.setGstin(data.getGstinNo());
                }
                if (data.getGstState() != null && !data.getGstState().isBlank()) {
                    statutory.selectGstState(data.getGstState());
                }
                if (data.getCinNo() != null && !data.getCinNo().isBlank()) {
                    statutory.setCinNo(data.getCinNo());
                }
                if (data.getTaxpayerType() != null && !data.getTaxpayerType().isBlank()) {
                    statutory.registrationNumbers().selectTaxpayerType(data.getTaxpayerType());
                }
                if (data.getGstinStatus() != null && !data.getGstinStatus().isBlank()) {
                    statutory.registrationNumbers().selectGstinStatus(data.getGstinStatus());
                }
                if (data.getGstinVerifiedOn() != null && !data.getGstinVerifiedOn().isBlank()) {
                    statutory.registrationNumbers().setGstinVerifiedOn(data.getGstinVerifiedOn());
                }
                if (data.getTransporterId() != null && !data.getTransporterId().isBlank()) {
                    statutory.registrationNumbers().setTransporterId(data.getTransporterId());
                }
                if (data.getVatNo() != null && !data.getVatNo().isBlank()) {
                    statutory.registrationNumbers().setVatNo(data.getVatNo());
                }
                if (data.getVatDate() != null && !data.getVatDate().isBlank()) {
                    statutory.registrationNumbers().setVatDate(data.getVatDate());
                }
                if (data.getCstNo() != null && !data.getCstNo().isBlank()) {
                    statutory.registrationNumbers().setCstNo(data.getCstNo());
                }
                if (data.getCstDate() != null && !data.getCstDate().isBlank()) {
                    statutory.registrationNumbers().setCstDate(data.getCstDate());
                }
                if (data.getExciseNo() != null && !data.getExciseNo().isBlank()) {
                    statutory.registrationNumbers().setExciseNo(data.getExciseNo());
                }
                if (data.getExciseDate() != null && !data.getExciseDate().isBlank()) {
                    statutory.registrationNumbers().setExciseDate(data.getExciseDate());
                }
                if (data.getServiceTaxNo() != null && !data.getServiceTaxNo().isBlank()) {
                    statutory.registrationNumbers().setServiceTaxNo(data.getServiceTaxNo());
                }
                if (data.getServiceTaxDate() != null && !data.getServiceTaxDate().isBlank()) {
                    statutory.registrationNumbers().setServiceTaxDate(data.getServiceTaxDate());
                }
                if (data.getServiceTaxCategory() != null && !data.getServiceTaxCategory().isBlank()) {
                    statutory.registrationNumbers().selectServiceTaxCategory(data.getServiceTaxCategory());
                }
                if (data.getSsiNo() != null && !data.getSsiNo().isBlank()) {
                    statutory.registrationNumbers().setSsiNo(data.getSsiNo());
                }
                if (data.getMicroSmallEstdNo() != null && !data.getMicroSmallEstdNo().isBlank()) {
                    statutory.registrationNumbers().setMicroSmallEstdNo(data.getMicroSmallEstdNo());
                }

                // Statutory Bank Details
                if (data.getBankName() != null && !data.getBankName().isBlank()) {
                    var bank = statutory.bankDetails();
                    bank.setBankDetails(data.getBankName(), data.getBankAccountNo(), data.getBankIfscCode());
                    if (data.getBankMicrCode() != null && !data.getBankMicrCode().isBlank()) {
                        bank.setMicrCode(data.getBankMicrCode());
                    }
                    if (data.getBankRtgsCode() != null && !data.getBankRtgsCode().isBlank()) {
                        bank.setRtgsCode(data.getBankRtgsCode());
                    }
                    if (data.getBankChequeLabel() != null && !data.getBankChequeLabel().isBlank()) {
                        bank.setChequeLabel(data.getBankChequeLabel());
                    }
                }
            }

            // Ledgers (Vendor: Purchase/Purchase Return; Customer/Channel: Sales/Sales Return)
            if (layout.hasFinanceSubTab(com.gsl.enums.FinanceSubTab.LEDGERS)) {
                if (data.getPurchaseLedger() != null && !data.getPurchaseLedger().isBlank()) {
                    financeTab.ledgers().selectPurchaseLedger(data.getPurchaseLedger());
                }
                if (data.getPurchaseReturnLedger() != null && !data.getPurchaseReturnLedger().isBlank()) {
                    financeTab.ledgers().selectPurchaseReturnLedger(data.getPurchaseReturnLedger());
                }
                if (data instanceof com.gsl.testdata.dto.MergedSalesCustomerData cust) {
                    if (cust.getSalesLedger() != null && !cust.getSalesLedger().isBlank()) {
                        financeTab.ledgers().selectSalesLedger(cust.getSalesLedger());
                    }
                    if (cust.getSalesReturnLedger() != null && !cust.getSalesReturnLedger().isBlank()) {
                        financeTab.ledgers().selectSalesReturnLedger(cust.getSalesReturnLedger());
                    }
                }
            }

            // General Ledger (Transact with these Ledgers & Applicable Sites)
            if (data.getTransactLedgers() != null && !data.getTransactLedgers().isEmpty()) {
                financeTab.generalLedger().fillLedgers(data.getTransactLedgers());
            }

            // TDS (Vendor, Customer, SubLedgerOther, SubLedgerEmployee)
            if (layout.hasFinanceSubTab(com.gsl.enums.FinanceSubTab.TDS) && data.isTdsApplicable()) {
                if (data.getTdsRows() != null && !data.getTdsRows().isEmpty()) {
                    financeTab.tds().configureTds(true, data.getTdsSource(), data.getTdsRows());
                } else {
                    financeTab.tds().setTdsApplicable(true, data.getTdsSource());
                }
            }

            int glCount = data.getTransactLedgers() != null ? data.getTransactLedgers().size() : 0;
            int tdsCount = data.getTdsRows() != null ? data.getTdsRows().size() : 0;
            StepSummaryBuffer.record("Finance Tab filled ("
                    + "PAN=" + nonNull(data.getPanNo())
                    + ", GST=" + nonNull(data.getGstCategory())
                    + (data.getGstinNo() != null && !data.getGstinNo().isBlank() ? " [" + data.getGstinNo() + "]" : "")
                    + (data.getBankName() != null ? ", Bank=" + data.getBankName() : "")
                    + (data.getPurchaseLedger() != null ? ", PurchaseGL=" + data.getPurchaseLedger() : "")
                    + (data.getPurchaseReturnLedger() != null ? ", PurRetGL=" + data.getPurchaseReturnLedger() : "")
                    + ", TransactGLs=" + glCount
                    + ", TDS=" + (data.isTdsApplicable() ? "Yes (" + tdsCount + " rows)" : "No")
                    + ")");
        });
    }

    /** Step "Click Save": Saves the master record and records save start time. */
    public static void clickSave(SubLedgerSaveCtx ctx, Runnable beforeSave, Runnable saveAction) {
        StepExecutor.step("Click Save", () -> {
            if (beforeSave != null)
                beforeSave.run();
            try {
                String invalidFields = ExtJsUtils.queryInvalidFields();
                if (!invalidFields.isBlank()) {
                    ReportLogger.warn("ExtJS reported invalid fields before Save: " + invalidFields);
                }
            } catch (Exception ignored) {}
            ctx.saveStartTime = java.time.LocalDateTime.now();
            try {
                com.gsl.reports.master.SubLedgerActualResultsHolder.get().setSaveStartTime(ctx.saveStartTime);
            } catch (Exception ignored) {}
            saveAction.run();
            ReportLogger.info(LogCategory.UI_ACTION, "Save button clicked.");
            try {
                String invalidAfter = ExtJsUtils.queryInvalidFields();
                if (!invalidAfter.isBlank()) {
                    ReportLogger.warn("ExtJS reported invalid fields AFTER Save: " + invalidAfter);
                }
            } catch (Exception ignored) {}
        });
    }

    /**
     * Step "Handle Post-Save Dialogs": Handles confirmation / info popup if
     * presented. Fails fast if an error dialog is displayed.
     */
    public static void handlePostSaveDialogs(SubLedgerSaveCtx ctx) {
        StepExecutor.step("Handle Post-Save Dialogs", () -> {
            try {
                if (SeleniumUtils.isElementPresent(com.gsl.pages.enums.CommonButton.OK.locator(), 3)) {
                    DocumentMessageBox msgBox = new DocumentMessageBox();
                    String msg = "";
                    String header = "";
                    try {
                        msg = msgBox.getMessageText();
                        header = msgBox.getHeaderStatus();
                    } catch (Exception ignored) {}
                    boolean isError = !msgBox.isSuccess() || (header != null && (
                            header.toLowerCase().contains("error")
                            || header.toLowerCase().contains("alert")
                            || header.toLowerCase().contains("failed")
                            || header.toLowerCase().contains("warning")
                            || header.toLowerCase().contains("validation")))
                            || (msg != null && (
                            msg.toLowerCase().contains("error")
                            || msg.toLowerCase().contains("failed")
                            || msg.toLowerCase().contains("required")
                            || msg.toLowerCase().contains("cannot be saved")
                            || msg.toLowerCase().contains("already exists")));
                    msgBox.clickOk();
                    if (isError) {
                        throw new IllegalStateException("Save rejected by dialog: [" + header + "] " + msg);
                    }
                    ReportLogger.pass("Dismissed confirmation OK dialog: " + msg);
                    StepSummaryBuffer.record("Post-save dialog dismissed.");
                }
            } catch (IllegalStateException e) {
                throw e;
            } catch (Exception ignored) {
                // Not all saves trigger an explicit modal alert
            }
        });
    }

    /** Step "Verify Save Result": Verifies saved status and sets context slid/slname (VR-02). */
    public static void verifySaveResult(SubLedgerSaveCtx ctx, SubLedgerData data) {
        StepExecutor.step("Verify Save Result", () -> {
            // Guard: If an error dialog is currently present on screen, save failed!
            if (SeleniumUtils.isElementPresent(com.gsl.pages.enums.CommonButton.OK.locator(), 1)) {
                DocumentMessageBox msgBox = new DocumentMessageBox();
                if (!msgBox.isSuccess()) {
                    String err = msgBox.getMessageText();
                    throw new IllegalStateException("Positive save failed with error dialog: " + err);
                }
            }
            ctx.slid = data.getSubLedgerId();
            ctx.slname = data.getSubLedgerName();
            ctx.saveConfirmed = true;
            ReportLogger.pass("Sub-Ledger saved successfully. ID: " + ctx.slid + ", Name: " + ctx.slname);
            StepSummaryBuffer.record("Save verified: ID=<b>" + ctx.slid + "</b> — <b>PASS</b>");
        });
    }

    /**
     * Step "Close Master Window": Closes the modal window returning to list page.
     * Defaults to positive scenario.
     */
    public static void closeMasterWindow(SubLedgerSaveCtx ctx, Runnable closeAction) {
        closeMasterWindow(ctx, closeAction, false);
    }

    /**
     * Step "Close Master Window": Closes the modal window returning to list page.
     * In Ginesys ExtJS, modal master windows reset the form on successful save for multi-entry;
     * closing the reset form or closing an unsaved negative form both prompt 'Discard changes? [Yes] [No]'.
     * Dismissing with 'Yes' returns cleanly to the list page without affecting the persisted DB record (VR-02).
     */
    public static void closeMasterWindow(SubLedgerSaveCtx ctx, Runnable closeAction, boolean isNegative) {
        StepExecutor.step("Close Master Window", () -> {
            if (closeAction != null) {
                try {
                    closeAction.run();
                    if (SeleniumUtils.isElementPresent(com.gsl.pages.enums.CommonButton.YES.locator(), 3)) {
                        SeleniumUtils.click(com.gsl.pages.enums.CommonButton.YES.locator(),
                                com.gsl.enums.WaitType.CLICKABLE, "Discard Changes: Yes", LogCategory.UI_ACTION);
                        ReportLogger.info("Discard Changes dialog dismissed (" + (isNegative ? "negative scenario" : "cleared multi-entry form") + ").");
                    }
                    ReportLogger.business("Sub-Ledger modal window closed.");
                } catch (Exception e) {
                    ReportLogger.info("Modal window already closed automatically: " + e.getMessage());
                }
            }
        });
    }

    /** Step "Database Validation": Leveled soft-step database validation. */
    public static void databaseValidation(SubLedgerSaveCtx ctx, Consumer<String> validator) {
        if (!com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.DB))
            return;
        softStep(ctx, "Database Validation", CombinedValidationError.Kind.DATABASE, () -> {
            validator.accept(ctx.slid);
            ReportLogger.pass("DB validated. Sub-Ledger ID: " + ctx.slid);
        });
    }

    /** Step "Database Snapshot Validation": Snapshot diff & audit trail validation. */
    public static void databaseSnapshotValidation(SubLedgerSaveCtx ctx, StepExecutor.StepAction action) {
        if (!com.gsl.validation.ValidationSwitches.run(com.gsl.validation.ValidationSwitches.Area.DB))
            return;
        softStep(ctx, "Database Snapshot Validation", CombinedValidationError.Kind.SNAPSHOT, action);
    }

    /** Executes an action as a soft step, deferring failures to finalizeAsserts. */
    public static void softStep(SubLedgerSaveCtx ctx, String stepName, CombinedValidationError.Kind kind,
            StepExecutor.StepAction action) {
        Throwable failure = StepExecutor.stepSoft(stepName, action);
        if (failure != null) {
            Throwable real = (failure.getMessage() != null && failure.getMessage().startsWith("Step failed: ")
                    && failure.getCause() != null) ? failure.getCause() : failure;
            ctx.deferred.add(CombinedValidationError.areaFrom(kind, stepName, real));
        }
    }

    /**
     * Step "Finalize save assertions": Aggregates all soft failures and throws
     * CombinedValidationError if any.
     */
    public static void finalizeAsserts(SubLedgerSaveCtx ctx) {
        StepExecutor.step("Finalize save assertions", () -> {
            List<CombinedValidationError.Area> areas = new ArrayList<>();
            com.gsl.validation.ui.UiValidationReporter.flushHeld();
            if (UiFailureCollector.hasPending()) {
                areas.add(CombinedValidationError.uiArea(UiFailureCollector.pending()));
                UiFailureCollector.clear();
            }
            areas.addAll(ctx.deferred);
            ctx.deferred.clear();
            try {
                ctx.softAssert.assertAll();
            } catch (AssertionError e) {
                areas.add(CombinedValidationError.areaFrom(
                        CombinedValidationError.Kind.OTHER, "Save-result assertions", e));
            }
            if (!areas.isEmpty())
                throw new CombinedValidationError(areas);
        });
    }

    private static String nonNull(String s) {
        return s != null ? s : "—";
    }
}
