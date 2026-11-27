package com.gsl.validation.ui.master;

import com.gsl.validation.ValidationSwitches;
import com.gsl.validation.ui.UiComponentValidator;
import com.gsl.validation.ui.UiComponentValidator.FieldSnapshot;
import com.gsl.validation.ui.UiFailureCollector;
import com.gsl.validation.ui.UiValidationFailure;
import com.gsl.validation.ui.UiValidationLevel;
import com.gsl.validation.ui.UiValidationReporter;
import com.gsl.validation.ui.UiValidationScope;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Common reporting and execution stage for Sub-Ledger Master UI validation
 * (Vendor, Customer, Sub Ledger - Other, Sub Ledger - Employee, Channel).
 *
 * <p>Parallels {@link com.gsl.validation.ui.voucher.VoucherUiValidationStage}.
 * Delegates component checks to {@link UiComponentValidator} and renders structured
 * multi-node results under the "UI Validation" Extent node.
 */
public final class SubLedgerUiValidationStage {

    private final SubLedgerUiSpec spec;
    private final boolean run = ValidationSwitches.run(ValidationSwitches.Area.UI);
    private final List<UiValidationFailure> results = new ArrayList<>();
    private final Map<String, FieldSnapshot> beforeFillSnapshots = new HashMap<>();

    private SubLedgerUiValidationStage(SubLedgerUiSpec spec) {
        this.spec = spec;
    }

    public static SubLedgerUiValidationStage forSpec(SubLedgerUiSpec spec) {
        return new SubLedgerUiValidationStage(spec);
    }

    /**
     * Phase 1: Blank form validation.
     * Checks Window Title, Header Information fields, Tabs presence and initial enabled state, and Page Footer buttons.
     */
    public SubLedgerUiValidationStage blankForm(UiValidationLevel level, boolean isEditMode) {
        if (!run) return this;

        // Window Title
        results.addAll(UiValidationScope.node("Window", () ->
                UiComponentValidator.validateWindowTitleStrict(
                        spec.windowTitleLocator(),
                        spec.domain().name() + "_WINDOW_TITLE",
                        spec.windowTitle(isEditMode),
                        level)
        ));

        // Header Information (ID, Name, Alias)
        results.addAll(UiValidationScope.node("Header Information", () -> {
            List<UiValidationFailure> f = new ArrayList<>();
            for (SubLedgerUiSpec.FieldSpec field : spec.headerFields()) {
                if (field.inputLocator() != null) {
                    beforeFillSnapshots.put(field.componentKey(), UiComponentValidator.captureField(field.inputLocator()));
                }
                f.addAll(UiComponentValidator.validateFieldBaselined(
                        field.componentKey(),
                        field.labelLocator(),
                        field.labelText(),
                        field.markerLocator(),
                        field.inputLocator(),
                        field.styleSpec(),
                        com.gsl.validation.ui.UiStyleBaseline.ENABLED_BEFORE_FILL,
                        level
                ));
            }
            return f;
        }));

        // Tabs
        results.addAll(UiValidationScope.node("Tabs", () -> {
            List<UiValidationFailure> f = new ArrayList<>();
            for (SubLedgerUiSpec.TabSpec tab : spec.tabs()) {
                String comp = "TAB_" + tab.key();
                f.addAll(UiComponentValidator.validateTabBaselined(
                        tab.locator(), comp, tab.label(), level));
            }
            return f;
        }));

        // Page Footer Buttons
        results.addAll(UiValidationScope.node("Page Footer", () -> {
            List<UiValidationFailure> f = new ArrayList<>();
            if (spec.saveButtonLocator() != null) {
                f.addAll(UiComponentValidator.validateButton(
                        spec.saveButtonLocator(), "FOOTER_SAVE", "Save", true, level));
            }
            if (spec.closeButtonLocator() != null) {
                f.addAll(UiComponentValidator.validateButton(
                        spec.closeButtonLocator(), "FOOTER_CLOSE", "Close", true,
                        com.gsl.utils.ui.FieldStyleSpec.FOOTER_LIGHT_BUTTON, level));
            }
            return f;
        }));

        return this;
    }

    /**
     * Executes tab fill action wrapped with before/after state snapshots.
     */
    public SubLedgerUiValidationStage tabFill(String tabKey, Runnable fillAction, UiValidationLevel level) {
        if (!run) {
            if (fillAction != null) fillAction.run();
            return this;
        }

        List<SubLedgerUiSpec.FieldSpec> fields = spec.fieldsForTab(tabKey);
        Map<String, FieldSnapshot> before = new HashMap<>();
        for (SubLedgerUiSpec.FieldSpec f : fields) {
            if (f.inputLocator() != null) {
                before.put(f.componentKey(), UiComponentValidator.captureField(f.inputLocator()));
            }
        }

        if (fillAction != null) fillAction.run();

        results.addAll(UiValidationScope.node(humanizeTabKey(tabKey), () -> {
            List<UiValidationFailure> r = new ArrayList<>();
            for (SubLedgerUiSpec.FieldSpec f : fields) {
                if (f.inputLocator() != null) {
                    FieldSnapshot beforeSnap = before.get(f.componentKey());
                    FieldSnapshot afterSnap = UiComponentValidator.captureField(f.inputLocator());
                    r.addAll(UiComponentValidator.validateFieldBeforeAfterBaselined(
                            f.componentKey(), "fill", beforeSnap, afterSnap, null, null));
                }
            }
            return r;
        }));

        return this;
    }

    /**
     * Phase 2: Post-fill validations across header and completed fields.
     */
    public SubLedgerUiValidationStage afterFill(UiValidationLevel level) {
        if (!run) return this;

        // Check header fields after fill
        results.addAll(UiValidationScope.node("Header Information", () -> {
            List<UiValidationFailure> f = new ArrayList<>();
            for (SubLedgerUiSpec.FieldSpec field : spec.headerFields()) {
                if (field.inputLocator() != null && beforeFillSnapshots.containsKey(field.componentKey())) {
                    FieldSnapshot before = beforeFillSnapshots.get(field.componentKey());
                    FieldSnapshot after = UiComponentValidator.captureField(field.inputLocator());
                    f.addAll(UiComponentValidator.validateFieldBeforeAfterBaselined(
                            field.componentKey(), "fill", before, after, null, null));
                }
            }
            return f;
        }));

        return this;
    }

    /**
     * Holds blank-form results so they can be merged into the unified report tree upon fill completion.
     */
    public SubLedgerUiValidationStage holdForFill() {
        if (!run) return this;
        UiValidationReporter.holdForFill(results);
        results.clear();
        return this;
    }

    /**
     * Renders accumulated/held UI validation results into the Extent report tree
     * and parks any FAIL entries in {@link UiFailureCollector}. Deliberately soft (does not throw).
     */
    public void finishDeferred() {
        if (!run) return;
        UiValidationReporter.renderDeferred(results);
        results.clear();
    }

    /**
     * Renders deferred and immediately asserts no failures.
     */
    public void finish() {
        finishDeferred();
        UiFailureCollector.assertNoPending();
    }

    private static String humanizeTabKey(String key) {
        if (key == null) return "General";
        String lower = key.toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
