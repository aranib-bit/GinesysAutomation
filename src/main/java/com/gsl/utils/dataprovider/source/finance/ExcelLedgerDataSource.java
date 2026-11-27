package com.gsl.utils.dataprovider.source.finance;

import com.gsl.config.ConfigFactory;
import com.gsl.pages.enums.master.LedgerNatureOption;
import com.gsl.testdata.Finance.Setup.Ledger.LedgerRow;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.Faker.FakerUtils;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.fixture.master.LedgerFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.LedgerScenarioType;
import com.gsl.utils.dataprovider.source.TestDataSource;
import io.github.sskorol.data.XlsxReader;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static io.github.sskorol.data.TestDataReader.use;

/**
 * {@code testdata.source=EXCEL} data source for Finance -> Ledger creation ({@code CreateLedger}).
 * Reads rows from {@code finLedgerPath} ({@code Finance/Setup/Ledger.xlsx}, sheet {@code Ledger}),
 * filters by the scenarios allowed for {@code testMethodName} (and {@code -Dledger.scenario}),
 * and stamps invocation metadata.
 */
public class ExcelLedgerDataSource implements TestDataSource<MergedFinanceLedgerData> {

    @Override
    public List<MergedFinanceLedgerData> load(String testMethodName) {
        String excelPath = ConfigFactory.getExcelDataConfig().finLedgerPath();
        List<LedgerScenarioType> allowedScenarios = LedgerFixtureFactory.scenariosFor(testMethodName);
        if (allowedScenarios.isEmpty()) {
            return List.of();
        }
        Set<LedgerScenarioType> allowedSet = Set.copyOf(allowedScenarios);

        List<LedgerRow> rows = use(XlsxReader.class)
                .withTarget(LedgerRow.class)
                .withSource(excelPath)
                .read()
                .toList();

        List<MergedFinanceLedgerData> result = rows.stream()
                .map(this::toMergedDto)
                .filter(d -> d.getScenarioType() != null && allowedSet.contains(d.getScenarioType()))
                .collect(Collectors.toList());

        Log.info("[ExcelLedgerDataSource] Loaded {} row(s) from '{}' for method '{}'",
                result.size(), excelPath, testMethodName);
        return TestDataSource.stampInvocations(result);
    }

    private MergedFinanceLedgerData toMergedDto(LedgerRow row) {
        LedgerScenarioType scenario = parseScenario(row.getScenarioType());
        LedgerNatureOption nature = LedgerNatureOption.fromDbCode(row.getNature());
        if (nature == null) {
            nature = LedgerNatureOption.GENERAL;
        }

        // Ensure unique Ledger Name & Abbreviation for positive Excel rows when template placeholder is used
        String uniqueSuffix = FakerUtils.randomPrefixedCode("", 2, 3);
        String name = nonBlank(row.getLedgerName());
        String abbre = nonBlank(row.getAbbreviation());
        if (scenario != null && scenario.kind() == com.gsl.utils.dataprovider.fixture.ScenarioMeta.Kind.POSITIVE) {
            if (name != null) name = name + " " + uniqueSuffix;
            if (abbre != null) abbre = abbre + uniqueSuffix;
        }

        List<String> sites = (row.getApplicableSites() != null && !row.getApplicableSites().isBlank())
                ? Arrays.stream(row.getApplicableSites().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toList())
                : List.of();

        String richTokens = scenario != null
                ? "Kind:" + scenario.kind().name() + " | Cov:" + scenario.coverage().name()
                        + " | Tabs:" + String.join(",", scenario.tabs())
                : "";
        MasterTestData mtd = new MasterTestData(richTokens, "Ledger Master", 0, "",
                nonBlank(row.getTestCaseId()) != null ? row.getTestCaseId() : (scenario != null ? scenario.name() : ""),
                1);

        return MergedFinanceLedgerData.builder()
                .masterTestData(mtd)
                .scenarioType(scenario)
                .ledgerName(name != null ? name : "")
                .abbreviation(abbre != null ? abbre : "")
                .groupName(nonBlank(row.getGroupName()))
                .nature(nature)
                .subLedgerApplicable(parseBool(row.getSubLedgerApplicable()))
                .siteApplicable(parseBool(row.getSiteApplicable()))
                .chequeLabel(nonBlank(row.getChequeLabel()))
                .tdsSource(nonBlank(row.getTdsSource()))
                .cstNo(nonBlank(row.getCstNo()))
                .lstNo(nonBlank(row.getLstNo()))
                .panNo(nonBlank(row.getPanNo()))
                .interestRate(nonBlank(row.getInterestRate()))
                .contactPerson(nonBlank(row.getContactPerson()))
                .mobileNo(nonBlank(row.getMobileNo()))
                .address(nonBlank(row.getAddress()))
                .city(nonBlank(row.getCity()))
                .stdCode(nonBlank(row.getStdCode()))
                .district(nonBlank(row.getDistrict()))
                .state(nonBlank(row.getState()))
                .pincode(nonBlank(row.getPincode()))
                .country(nonBlank(row.getCountry()))
                .phoneNo1(nonBlank(row.getPhoneNo1()))
                .phoneNo2(nonBlank(row.getPhoneNo2()))
                .phoneNo3(nonBlank(row.getPhoneNo3()))
                .faxNo1(nonBlank(row.getFaxNo1()))
                .faxNo2(nonBlank(row.getFaxNo2()))
                .email(nonBlank(row.getEmail()))
                .website(nonBlank(row.getWebsite()))
                .applicableSites(sites)
                .build();
    }

    private static LedgerScenarioType parseScenario(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LedgerScenarioType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            Log.warn("[ExcelLedgerDataSource] Unknown ScenarioType in Excel: '{}'", raw);
            return null;
        }
    }

    private static boolean parseBool(String raw) {
        if (raw == null) return false;
        String s = raw.trim().toLowerCase();
        return s.equals("yes") || s.equals("true") || s.equals("y") || s.equals("1");
    }

    private static String nonBlank(String s) {
        return (s != null && !s.isBlank()) ? s.trim() : null;
    }
}
