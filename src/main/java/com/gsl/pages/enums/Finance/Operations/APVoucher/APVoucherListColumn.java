package com.gsl.pages.enums.Finance.Operations.APVoucher;

import com.gsl.pages.enums.Finance.Operations.Common.ApprovalStatus;
import com.gsl.pages.enums.Finance.Operations.Common.PaymentMethod;
import com.gsl.pages.enums.Finance.Operations.Common.PaymentStatus;
import com.gsl.utils.list.FilterChoice;

import com.gsl.pages.enums.Finance.Operations.Common.ColumnDataType;
import com.gsl.pages.enums.Finance.Operations.Common.CommonVoucherListColumn;
import com.gsl.pages.enums.Finance.Operations.Common.IVoucherListColumn;

/**
 * List-grid columns specific to AP Voucher — columns shared identically with AR/GV live
 * in {@link CommonVoucherListColumn}. None of these is mandatory (all appear in AP's
 * "Columns" chooser).
 *
 * <p>{@code SLID}'s data type is assumed {@link ColumnDataType#STRING} (sub-ledger IDs are
 * often alphanumeric) — confirm against real data if it's actually numeric.
 */
public enum APVoucherListColumn implements IVoucherListColumn {

    PAYMENT_AMT_CR("Payment Amt (Cr)", ColumnDataType.DECIMAL, false),
    ON_ACCOUNT("On Account", ColumnDataType.BOOLEAN, false),
    SLID("SLID", ColumnDataType.STRING, false),
    SL_NAME("SL Name", ColumnDataType.STRING, false),
    BRS_DATE("BRS Date", ColumnDataType.DATE, false),
    /** Checkbox-list filter in the grid (labels in {@link ApprovalStatus}). */
    APPROVAL_STATUS("Approval Status", ColumnDataType.ENUM_STATUS, false, ApprovalStatus.class),
    /** Checkbox-list filter in the grid (labels in {@link PaymentMethod}). */
    PAYMENT_METHOD("Payment Method", ColumnDataType.ENUM_STATUS, false, PaymentMethod.class),
    /** Checkbox-list filter in the grid (labels in {@link PaymentStatus}). */
    PAYMENT_STATUS("Payment Status", ColumnDataType.ENUM_STATUS, false, PaymentStatus.class);

    private final String headerText;
    private final ColumnDataType dataType;
    private final boolean mandatory;
    private final Class<? extends FilterChoice> choices;

    APVoucherListColumn(String headerText, ColumnDataType dataType, boolean mandatory) {
        this(headerText, dataType, mandatory, null);
    }

    APVoucherListColumn(String headerText, ColumnDataType dataType, boolean mandatory, Class<? extends FilterChoice> choices) {
        this.headerText = headerText;
        this.dataType = dataType;
        this.mandatory = mandatory;
        this.choices = choices;
    }

    @Override
    public Class<? extends FilterChoice> choices() {
        return choices;
    }

    @Override
    public String headerText() {
        return headerText;
    }

    @Override
    public ColumnDataType dataType() {
        return dataType;
    }

    @Override
    public boolean mandatory() {
        return mandatory;
    }

    @Override
    public String columnIdXPath() {
        return "//span[normalize-space()='" + headerText
                + "']/ancestor::div[contains(@id,'gridcolumn')]/@id";
    }
}
