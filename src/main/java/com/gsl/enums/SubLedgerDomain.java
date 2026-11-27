package com.gsl.enums;

import com.gsl.pages.enums.topmenucomponent.MainModuleType;

/**
 * Domain specification for Sub-Ledger master entities in Ginesys ERP.
 *
 * <p>In Ginesys ERP, Vendor (Supplier), Sub Ledger (Others), Sub Ledger (Employees),
 * and Customer all share the underlying {@code finsl} table, Account Class classification
 * ({@code admcls.clstype}), and the identical multi-tab modal creation window.
 *
 * <p>Parallels {@link VoucherDomain} for Finance vouchers.
 */
public enum SubLedgerDomain {

    VENDOR(
            "Vendor",
            "S",
            MainModuleType.PROCUREMENT,
            "Vendor",
            "Add Vendor",
            "Edit Vendor",
            "Vendor",
            "Vendor ID",
            "Name"
    ),
    SUB_LEDGER_OTHER(
            "Sub Ledger - Others",
            "O",
            MainModuleType.FINANCE,
            "SLOthers",
            "Add Sub Ledger - Other",
            "Edit Sub Ledger - Other",
            "Sub Ledger - Others",
            "Sub Ledger ID",
            "Name"
    ),
    SUB_LEDGER_EMPLOYEE(
            "Sub Ledger - Employees",
            "E",
            MainModuleType.FINANCE,
            "SLEmployees",
            "Add Sub Ledger - Employee",
            "Edit Sub Ledger - Employee",
            "Sub Ledger - Employees",
            "Employee ID",
            "Name"
    ),
    CUSTOMER(
            "Customer",
            "C",
            MainModuleType.SALESDISTRUBTION,
            "Customer",
            "Add Customer",
            "Edit Customer",
            "Customer",
            "Customer ID",
            "Name"
    ),
    CHANNEL(
            "Channel",
            "H",
            MainModuleType.SALESDISTRUBTION,
            "Channel",
            "Add: Channel",
            "Edit: Channel",
            "Channel",
            "Channel ID",
            "Channel Name"
    );

    private final String displayName;
    private final String clsType;
    private final MainModuleType mainModule;
    private final String menuShortcode;
    private final String addFormHeader;
    private final String editFormHeader;
    private final String listPageHeader;
    private final String idFieldLabel;
    private final String nameFieldLabel;

    SubLedgerDomain(
            String displayName,
            String clsType,
            MainModuleType mainModule,
            String menuShortcode,
            String addFormHeader,
            String editFormHeader,
            String listPageHeader,
            String idFieldLabel,
            String nameFieldLabel) {
        this.displayName = displayName;
        this.clsType = clsType;
        this.mainModule = mainModule;
        this.menuShortcode = menuShortcode;
        this.addFormHeader = addFormHeader;
        this.editFormHeader = editFormHeader;
        this.listPageHeader = listPageHeader;
        this.idFieldLabel = idFieldLabel;
        this.nameFieldLabel = nameFieldLabel;
    }

    public String getDisplayName() { return displayName; }
    public String getClsType() { return clsType; }
    public MainModuleType getMainModule() { return mainModule; }
    public String getMenuShortcode() { return menuShortcode; }
    public String getAddFormHeader() { return addFormHeader; }
    public String getEditFormHeader() { return editFormHeader; }
    public String getListPageHeader() { return listPageHeader; }
    public String getIdFieldLabel() { return idFieldLabel; }
    public String getNameFieldLabel() { return nameFieldLabel; }

    public String getWindowContainerXPath() {
        return "//div[contains(@class,'x-window') and not(contains(@class,'x-hidden-offsets')) and not(contains(@class,'x-hide-offsets')) and not(contains(@style,'display: none'))]"
                + "[.//*[normalize-space()='" + addFormHeader + "']"
                + " or .//*[normalize-space()='" + editFormHeader + "']"
                + " or .//div[contains(@class,'x-window-header')]//*[contains(text(),'" + displayName + "') or contains(text(),'Sub Ledger') or contains(text(),'Customer')]]";
    }

    public com.gsl.pages.pagecomponent.Common.subledger.SubLedgerLayout layout() {
        return switch (this) {
            case VENDOR -> com.gsl.pages.pagecomponent.Common.subledger.SubLedgerLayout.vendorLayout();
            case CUSTOMER -> com.gsl.pages.pagecomponent.Common.subledger.SubLedgerLayout.customerLayout();
            case SUB_LEDGER_OTHER -> com.gsl.pages.pagecomponent.Common.subledger.SubLedgerLayout.subLedgerOtherLayout();
            case SUB_LEDGER_EMPLOYEE -> com.gsl.pages.pagecomponent.Common.subledger.SubLedgerLayout.subLedgerEmployeeLayout();
            case CHANNEL -> com.gsl.pages.pagecomponent.Common.subledger.SubLedgerLayout.channelLayout();
        };
    }
}
