package com.gsl.testdata.dto;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.StampableInvocationData;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerEmployeeScenarioType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Merged test data DTO for Sub Ledger - Employees (Finance -> Setup -> Chart of Accounts -> Sub Ledger - Employees),
 * implementing {@link SubLedgerData} and {@link StampableInvocationData}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MergedSubLedgerEmployeeData implements StampableInvocationData, SubLedgerData {

    private MasterTestData masterTestData;

    // ─── Header Information ───────────────────────────────────────────────────
    private String employeeId;
    private String employeeName;
    @Builder.Default
    private String alias = "";

    // ─── General Information ──────────────────────────────────────────────────
    private String className;
    private String arLedger;
    private String transporterName;
    private String chequeLabel;
    @Builder.Default
    private boolean panAvailable = true;
    private String panNo;
    private String remarks;

    // ─── GST Details (on General tab for Employee) ───────────────────────────
    @Builder.Default
    private String gstCategory = "Unregistered";
    private String gstinNo;
    private String gstState;

    // ─── Address / Billing ────────────────────────────────────────────────────
    private String contactPerson;
    private String mobileNo;
    private String address;
    private String city;
    private String district;
    private String pincode;
    private String officeNo1;
    private String officeNo2;
    private String officeNo3;
    private String residenceNo;
    private String faxNo;
    private String email;
    private String alternativeEmail;
    private String website;
    @Builder.Default
    private boolean shippingSameAsBilling = true;

    // ─── Finance Settings ─────────────────────────────────────────────────────
    @Builder.Default
    private List<com.gsl.pages.pagecomponent.Common.subledger.finance.TransactLedgerEntry> transactLedgers = new ArrayList<>();
    @Builder.Default
    private boolean tdsApplicable = false;
    private String tdsSource;
    @Builder.Default
    private List<com.gsl.pages.pagecomponent.Common.subledger.finance.TdsRowEntry> tdsRows = new ArrayList<>();

    // ─── Invocation metadata (StampableInvocationData) ─────────────────────────
    private int invocationIndex;
    private int totalInvocations;

    // ─── Scenario metadata ────────────────────────────────────────────────────
    private SubLedgerEmployeeScenarioType scenarioType;

    // ─── DB / Diagnostics metadata ───────────────────────────────────────────
    @Builder.Default
    private List<String> dbGatheringLog = new ArrayList<>();

    @Override
    public SubLedgerDomain getDomain() {
        return SubLedgerDomain.SUB_LEDGER_EMPLOYEE;
    }

    @Override
    public String getSubLedgerId() {
        return employeeId;
    }

    @Override
    public String getSubLedgerName() {
        return employeeName;
    }

    @Override
    public String getArApLedger() {
        return arLedger;
    }

    @Override
    public boolean isTdsApplicable() {
        return tdsApplicable;
    }

    @Override
    public int getInvocationIndex() {
        return invocationIndex;
    }

    @Override
    public void setInvocationIndex(int invocationIndex) {
        this.invocationIndex = invocationIndex;
    }

    @Override
    public int getTotalInvocations() {
        return totalInvocations;
    }

    @Override
    public void setTotalInvocations(int totalInvocations) {
        this.totalInvocations = totalInvocations;
    }
}
