package com.gsl.validation.ui.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.utils.ui.FieldStyleSpec;
import com.gsl.validation.ui.UiElementType;
import org.openqa.selenium.By;

import java.util.List;

/**
 * Data-only specification interface for a Sub-Ledger master creation window (Vendor, Customer,
 * Sub Ledger - Others, Sub Ledger - Employees, Channel).
 * Mirrors {@link com.gsl.validation.ui.voucher.VoucherUiSpec}.
 */
public interface SubLedgerUiSpec {

    SubLedgerDomain domain();

    default String windowTitle(boolean isEdit) {
        return isEdit ? domain().getEditFormHeader() : domain().getAddFormHeader();
    }

    By windowTitleLocator();

    List<TabSpec> tabs();

    List<FieldSpec> headerFields();

    default List<FieldSpec> fieldsForTab(String tabKey) {
        return List.of();
    }

    By saveButtonLocator();

    By closeButtonLocator();

    record TabSpec(String key, String label, By locator, List<SubTabSpec> subTabs) {
        public TabSpec(String key, String label, By locator) {
            this(key, label, locator, List.of());
        }
    }

    record SubTabSpec(String key, String label, By locator) {}

    record FieldSpec(
            String componentKey,
            String labelText,
            By labelLocator,
            By markerLocator,
            By inputLocator,
            FieldStyleSpec styleSpec,
            UiElementType elementType,
            boolean required
    ) {
        public FieldSpec(String componentKey, String labelText, By labelLocator, By inputLocator,
                         FieldStyleSpec styleSpec, UiElementType elementType, boolean required) {
            this(componentKey, labelText, labelLocator, null, inputLocator, styleSpec, elementType, required);
        }
    }
}
