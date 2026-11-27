package com.gsl.testdata.Procurement.Setup.Vendor;

import com.gsl.pages.enums.master.CreditRuleViolationOption;
import com.gsl.testdata.annotations.Mandatory;
import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Test-data model for Vendor Master "Sales" tab.
 * Covers Document Settings (disabled on Vendor clstype='S'), Agent Details,
 * Credit Settings, Credit Verification, and Outgoing Logistics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Sheet(name = "Sales")
public class VendorSalesSettings {

    @Mandatory
    @Column(name = "TestCaseID")
    private String testCaseId;

    @Column(name = "Trade Group")
    private String tradeGroup;

    @Column(name = "Sales Term")
    private String salesTerm;

    @Column(name = "Sales Form")
    @Builder.Default
    private String salesForm = "None";

    @Column(name = "Due Date Basis")
    @Builder.Default
    private String dueDateBasis = "Entry Date";

    @Column(name = "Price List Name")
    private String priceListName;

    // Agent Details
    private String agentName;
    private String commissionPct;

    // Credit Settings
    private String creditRating;
    private String invoiceDueDateDays;
    private String interestChargedPct;

    // Credit Verification
    @Builder.Default
    private CreditRuleViolationOption creditRuleViolation = CreditRuleViolationOption.NONE;

    @Column(name = "Credit Limit")
    private BigDecimal creditLimit;

    private String tolerancePct;

    @Column(name = "Credit Days")
    private Integer creditDays;

    private String overdueAmount;

    @Column(name = "Action on Credit Limit Exceed")
    private String actionOnCreditLimitExceed;

    @Column(name = "Action on Credit Days Exceed")
    private String actionOnCreditDaysExceed;

    @Column(name = "Logistics Applicable")
    @Builder.Default
    private boolean logisticsApplicable = false;
}
