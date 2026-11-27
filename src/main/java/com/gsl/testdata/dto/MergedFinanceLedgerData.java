package com.gsl.testdata.dto;

import com.gsl.pages.enums.master.LedgerNatureOption;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.StampableInvocationData;
import com.gsl.utils.dataprovider.fixture.master.LedgerScenarioType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Test data DTO for Finance -> Setup -> Chart of Accounts -> Ledger ({@code fingl}).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MergedFinanceLedgerData implements StampableInvocationData {

    private MasterTestData masterTestData;

    // ─── Header ───────────────────────────────────────────────────────────────
    private String ledgerName;
    private String abbreviation;

    // ─── General ──────────────────────────────────────────────────────────────
    private String groupName;
    @Builder.Default
    private LedgerNatureOption nature = LedgerNatureOption.GENERAL;
    @Builder.Default
    private boolean subLedgerApplicable = false;
    @Builder.Default
    private boolean siteApplicable = false;

    // ─── Others ───────────────────────────────────────────────────────────────
    private String chequeLabel;
    private String tdsSource;
    private String cstNo;
    private String lstNo;
    private String panNo;
    private String interestRate;

    // ─── Communication ────────────────────────────────────────────────────────
    private String contactPerson;
    private String mobileNo;
    private String address;
    private String city;
    private String stdCode;
    private String district;
    private String state;
    private String pincode;
    private String country;
    private String phoneNo1;
    private String phoneNo2;
    private String phoneNo3;
    private String faxNo1;
    private String faxNo2;
    private String email;
    private String website;

    // ─── Applicable Sites ─────────────────────────────────────────────────────
    @Builder.Default
    private List<String> applicableSites = new ArrayList<>();

    // ─── Invocation & Scenario Metadata ───────────────────────────────────────
    private int invocationIndex;
    private int totalInvocations;
    private LedgerScenarioType scenarioType;

    @Builder.Default
    private List<String> dbGatheringLog = new ArrayList<>();

    public boolean isNegativeScenario() {
        return scenarioType != null && scenarioType.kind() == com.gsl.utils.dataprovider.fixture.ScenarioMeta.Kind.NEGATIVE;
    }
}
