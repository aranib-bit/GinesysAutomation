package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.flow.master.SubLedgerSaveCtx;
import com.gsl.flow.master.SubLedgerSaveFlowSteps;
import com.gsl.pages.Common.DocumentMessageBox;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;
import com.gsl.reports.ReportLogger;
import com.gsl.reports.StepExecutor;
import com.gsl.reports.StepSummaryBuffer;
import com.gsl.reports.master.SubLedgerActualResultsHolder;
import com.gsl.testdata.InvocationData;
import com.gsl.testdata.dto.SubLedgerData;
import com.gsl.utils.Selenium.SeleniumUtils;
import com.gsl.validation.db.master.SubLedgerDbContext;
import com.gsl.validation.db.master.SubLedgerDbValidator;
import com.gsl.validation.snapshot.DocumentContext;
import com.gsl.validation.snapshot.ExpectedChangeSet;
import com.gsl.validation.snapshot.SnapshotService;
import com.gsl.validation.snapshot.VoucherSnapshot;
import com.gsl.validation.snapshot.VoucherSnapshotValidator;
import com.gsl.validation.snapshot.finance.Aud2SnapshotDao;
import com.gsl.validation.snapshot.finance.AuditStateSummary;
import com.gsl.validation.snapshot.master.SubLedgerCreateChangeSets;
import com.gsl.validation.snapshot.master.SubLedgerDocumentContextResolver;
import com.gsl.validation.snapshot.master.SubLedgerPersistenceMapFactory;

import java.util.Collections;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

/**
 * Reusable behavior BiPredicates for Sub-Ledger scenarios.
 * Parallels {@code ArVoucherPredicateFactory} /
 * {@code ApVoucherPredicateFactory}.
 */
public final class SubLedgerPredicateFactory {

    private SubLedgerPredicateFactory() {
    }

    /**
     * Shared behavior for all positive creation scenarios across all Sub-Ledger
     * domains.
     * Fills the form, clicks Save, handles post-save dialogs, verifies save result,
     * closes modal, runs Level 1-3 DB validation via softStep, and finalizes
     * asserts.
     */
    public static <D extends SubLedgerData & InvocationData, P extends SubLedgerMasterWindow> Supplier<BiPredicate<D, P>> positiveCreateBehavior() {
        return () -> (data, page) -> {
            SubLedgerSaveCtx ctx = new SubLedgerSaveCtx();
            SubLedgerActualResultsHolder h = SubLedgerActualResultsHolder.get();
            if (h != null) {
                h.setTestData(data);
                h.setSlid(data.getSubLedgerId());
            }

            // Phase 1: Blank form UI validation (Window, Header, Tabs, Footer)
            page.uiStage().blankForm(com.gsl.validation.ui.UiValidationLevel.SMOKE, false).holdForFill();

            // Phase 2: Form filling with per-tab before/after capture
            SubLedgerSaveFlowSteps.fillHeader(page, data);
            page.uiStage().tabFill("GENERAL", () -> SubLedgerSaveFlowSteps.fillGeneralTab(page, data),
                    com.gsl.validation.ui.UiValidationLevel.SMOKE);

            // Domain-specific tab filling delegated via polymorphic strategy (VR-07)
            com.gsl.flow.master.SubLedgerDomainFiller.forDomain(page.getDomain()).fillDomainTabs(page, data);

            page.uiStage().tabFill("FINANCE", () -> SubLedgerSaveFlowSteps.fillFinanceTab(page, data),
                    com.gsl.validation.ui.UiValidationLevel.SMOKE);

            // Phase 3: Post-fill UI validation stage (before clicking save)
            StepExecutor.step("UI Validation", () -> {
                page.uiStage().afterFill(com.gsl.validation.ui.UiValidationLevel.SMOKE).finishDeferred();

                AuditStateSummary auditState = AuditStateSummary.resolveFor(
                        SubLedgerPersistenceMapFactory.build(page.getDomain()));
                StepSummaryBuffer.record(auditState.toSummaryLine("Audit State — Before Save"));
                SubLedgerActualResultsHolder.get().setAuditState(auditState);
            });

            // Phase 4: Save & post-save handling
            SubLedgerSaveFlowSteps.clickSave(ctx, null, page::clickSave);
            SubLedgerSaveFlowSteps.handlePostSaveDialogs(ctx);
            SubLedgerSaveFlowSteps.verifySaveResult(ctx, data);
            SubLedgerSaveFlowSteps.closeMasterWindow(ctx, page::clickClose);

            // Phase 5: Database validation
            SubLedgerSaveFlowSteps.databaseValidation(ctx, slid -> {
                new SubLedgerDbValidator().validate(SubLedgerDbContext.builder()
                        .domain(page.getDomain())
                        .slid(slid)
                        .testData(data)
                        .saveStartTime(ctx.saveStartTime)
                        .build());
            });

            // Phase 5b: Database Snapshot & Audit Validation
            SubLedgerSaveFlowSteps.databaseSnapshotValidation(ctx, () -> {
                DocumentContext context = new SubLedgerDocumentContextResolver().resolve(ctx.slid, page.getDomain());
                VoucherSnapshot before = new VoucherSnapshot(Collections.emptyMap());
                VoucherSnapshot after = new SnapshotService(new Aud2SnapshotDao()).capture(context);
                ExpectedChangeSet changeSet = SubLedgerCreateChangeSets.build(context, data);

                VoucherSnapshotValidator validator = new VoucherSnapshotValidator();
                validator.validate(page.getDomain().getDisplayName() + " Master Create — Snapshot Validation — [" + ctx.slid + "]",
                        context, before, after, changeSet);
                validator.assertAll();
                ReportLogger.pass("Snapshot validation complete. Sub-Ledger ID: " + ctx.slid);
            });

            // Phase 6: Finalize all soft asserts (flushes held UI validation results & asserts)
            SubLedgerSaveFlowSteps.finalizeAsserts(ctx);
            return ctx.saveConfirmed && ctx.slid != null;
        };

    }

    /**
     * Shared behavior for form validation negative scenarios.
     * Fills incomplete/invalid fields, attempts save, asserts validation error popup or inline invalid fields,
     * matches error keywords against SubLedgerNegativeValidation, and runs Level 4 DB validation asserting no row was persisted.
     */
    public static <D extends SubLedgerData & InvocationData, P extends SubLedgerMasterWindow> Supplier<BiPredicate<D, P>> negativeFormValidationBehavior() {
        return () -> (data, page) -> {
            SubLedgerSaveCtx ctx = new SubLedgerSaveCtx();
            SubLedgerActualResultsHolder negHolder = SubLedgerActualResultsHolder.get();
            if (negHolder != null) {
                negHolder.setTestData(data);
                negHolder.setSlid(data.getSubLedgerId());
                negHolder.setNegativeScenario(true);
                if (data.getScenarioType() != null && data.getScenarioType().getNegativeValidation() != null) {
                    negHolder.setNegativeExpectedMessage(data.getScenarioType().getNegativeValidation().expectedSummary());
                }
            }

            // Run blank-form UI validation
            page.uiStage().blankForm(com.gsl.validation.ui.UiValidationLevel.SMOKE, false).finishDeferred();

            // Fill Header & Tabs according to test data
            SubLedgerSaveFlowSteps.fillHeader(page, data);
            SubLedgerSaveFlowSteps.fillGeneralTab(page, data);

            // Domain-specific tab filling delegated via polymorphic strategy (VR-07)
            com.gsl.flow.master.SubLedgerDomainFiller.forDomain(page.getDomain()).fillDomainTabs(page, data);

            SubLedgerSaveFlowSteps.fillFinanceTab(page, data);

            StepExecutor.step("Attempt Save (Expecting Validation Failure)", () -> {
                page.clickSave();
                ReportLogger.info("Attempted save with invalid/incomplete data.");
            });

            final boolean[] validationConfirmed = new boolean[]{false};
            StepExecutor.step("Verify Form Error / Modal Alert", () -> {
                String actualMsg = null;
                boolean dialogFound = false;

                if (SeleniumUtils.isElementPresent(com.gsl.pages.enums.CommonButton.OK.locator(), 3)) {
                    DocumentMessageBox msgBox = new DocumentMessageBox();
                    dialogFound = true;
                    actualMsg = msgBox.getMessageText();
                    msgBox.clickOk();
                    if (actualMsg == null || actualMsg.isBlank()) {
                        org.testng.Assert.fail("Validation dialog appeared but message text could not be read (VR-15).");
                    }
                }

                if (actualMsg == null || actualMsg.isBlank()) {
                    actualMsg = com.gsl.utils.Selenium.ExtJsUtils.queryInvalidFields();
                }

                if (actualMsg == null || actualMsg.isBlank()) {
                    org.testng.Assert.fail("Expected negative validation error dialog or invalid field highlight, but none was observed.");
                }

                com.gsl.reports.master.SubLedgerActualResultsHolder.get().setNegativeActualMessage(actualMsg);

                SubLedgerNegativeValidation expected = (data.getScenarioType() != null)
                        ? data.getScenarioType().getNegativeValidation()
                        : null;

                org.testng.Assert.assertNotNull(expected, "Negative scenario " + data.getScenarioType()
                        + " must define a non-null SubLedgerNegativeValidation contract (VR-01)");

                boolean matches = expected.matches(actualMsg);
                org.testng.Assert.assertTrue(matches,
                        "Validation error observed ('" + actualMsg + "') did not match expected message: ["
                                + expected.expectedSummary() + "] (VR-17)");
                ReportLogger.pass("Expected validation error confirmed: '" + actualMsg + "' matched ["
                        + expected.expectedSummary() + "]");
                validationConfirmed[0] = true;
            });

            // In negative flow, discarding dirty changes when closing is expected
            SubLedgerSaveFlowSteps.closeMasterWindow(ctx, page::clickClose, true);

            SubLedgerSaveFlowSteps.databaseValidation(ctx, slid -> {
                new SubLedgerDbValidator().validate(SubLedgerDbContext.builder()
                        .domain(page.getDomain())
                        .slid(data.getSubLedgerId())
                        .testData(data)
                        .build());
            });

            SubLedgerSaveFlowSteps.finalizeAsserts(ctx);
            return validationConfirmed[0];
        };
    }

    /**
     * Shared behavior for boundary tests (max field lengths).
     */
    public static <D extends SubLedgerData & InvocationData, P extends SubLedgerMasterWindow> Supplier<BiPredicate<D, P>> boundaryPassBehavior() {
        return positiveCreateBehavior();
    }
}
