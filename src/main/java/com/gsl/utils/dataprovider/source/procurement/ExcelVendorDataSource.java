package com.gsl.utils.dataprovider.source.procurement;

import com.gsl.config.ConfigFactory;
import com.gsl.testdata.MasterTestData;
import com.gsl.testdata.Procurement.Setup.Vendor.*;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.Log;
import com.gsl.enums.SubLedgerDomain;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerIdGenerator;
import com.gsl.utils.dataprovider.fixture.master.VendorScenarioType;
import com.gsl.utils.dataprovider.source.TestDataSource;
import io.github.sskorol.data.XlsxReader;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static io.github.sskorol.data.TestDataReader.use;

/**
 * Excel data source for Procurement Vendor Master creation ({@code CreateVendor}),
 * mirroring {@link com.gsl.utils.dataprovider.source.finance.ExcelApVoucherDataSource}.
 *
 * <p>Reads the configured {@code procVendorPath} Excel workbook (composed of Header, General,
 * Procurement, Sales, Finance sheets), joins them by {@code TestCaseID}, correlates with
 * {@code MasterTestData}, and expands into invocation-stamped {@link MergedProcurementVendorData} rows.
 */
public class ExcelVendorDataSource implements TestDataSource<MergedProcurementVendorData> {

    @Override
    public List<MergedProcurementVendorData> load(String testMethodName) {
        String vendorExcelPath = ConfigFactory.getExcelDataConfig().procVendorPath();

        // 1. Read MasterTestData
        List<MasterTestData> masterData = new ArrayList<>();
        try {
            masterData = use(XlsxReader.class)
                    .withTarget(MasterTestData.class)
                    .withSource(ConfigFactory.getExcelDataConfig().MasterTestData())
                    .read()
                    .toList();
        } catch (Exception e) {
            Log.warn("[ExcelVendorDataSource] Could not read MasterTestData.xlsx: {}", e.getMessage());
        }

        List<MasterTestData> matchedMaster = masterData.stream()
                .filter(tc -> testMethodName.equalsIgnoreCase(tc.getTestcasename()))
                .collect(Collectors.toList());

        List<MergedProcurementVendorData> mergedList = new ArrayList<>();

        // Try reading multi-sheet structure first
        try {
            List<VendorHeaderInformation> headers = use(XlsxReader.class)
                    .withTarget(VendorHeaderInformation.class)
                    .withSource(vendorExcelPath)
                    .read()
                    .toList();

            List<VendorGeneralInformation> generals = use(XlsxReader.class)
                    .withTarget(VendorGeneralInformation.class)
                    .withSource(vendorExcelPath)
                    .read()
                    .toList();

            List<VendorProcurementSettings> procurements = use(XlsxReader.class)
                    .withTarget(VendorProcurementSettings.class)
                    .withSource(vendorExcelPath)
                    .read()
                    .toList();

            // Optional columns (absent in older workbooks): silent no-op when missing, defaults stay.
            com.gsl.utils.io.OptionalColumnMerger.mergeByOneKey(vendorExcelPath, "Procurement", "TestCaseID",
                    "Cash Discount Percentage", procurements, VendorProcurementSettings::getTestCaseId,
                    VendorProcurementSettings::setCashDiscountPct, "[ExcelVendorDataSource]");
            com.gsl.utils.io.OptionalColumnMerger.mergeByOneKey(vendorExcelPath, "Procurement", "TestCaseID",
                    "Cash Discount Allowed Days", procurements, VendorProcurementSettings::getTestCaseId,
                    VendorProcurementSettings::setCashDiscountAllowedDays, "[ExcelVendorDataSource]");

            List<VendorFinanceSettings> finances = use(XlsxReader.class)
                    .withTarget(VendorFinanceSettings.class)
                    .withSource(vendorExcelPath)
                    .read()
                    .toList();

            List<VendorSalesSettings> sales = new ArrayList<>();
            try {
                sales = use(XlsxReader.class)
                        .withTarget(VendorSalesSettings.class)
                        .withSource(vendorExcelPath)
                        .read()
                        .toList();
            } catch (Exception ignored) {
                // Sales tab is optional for basic vendor creation
            }

            String scenarioFilter = System.getProperty("vendor.scenario");
            boolean isPositiveMethod = "createVendor".equalsIgnoreCase(testMethodName);
            boolean isNegativeMethod = "createVendorNegativeBoundary".equalsIgnoreCase(testMethodName);

            for (VendorHeaderInformation header : headers) {
                if (header != null && header.getVendorId() != null) {
                    header.setVendorId(SubLedgerIdGenerator.resolveId(header.getVendorId(), SubLedgerDomain.VENDOR));
                }
                String tcId = header != null ? header.getTestCaseId() : "";

                // Scenario filter support (-Dvendor.scenario=<NAME>)
                if (scenarioFilter != null && !scenarioFilter.isBlank()) {
                    boolean matchesFilter = tcId.equalsIgnoreCase(scenarioFilter.trim())
                            || (header != null && header.getVendorName() != null && header.getVendorName().equalsIgnoreCase(scenarioFilter.trim()));
                    if (!matchesFilter) {
                        continue;
                    }
                }

                // Filter by test method scope and map to concrete VendorScenarioType (VR-05)
                VendorScenarioType scenario = resolveScenarioType(tcId, isPositiveMethod);
                boolean isNegOrBnd = scenario.isNegative() || scenario.name().startsWith("BOUND_") || scenario.name().startsWith("INLINE_");
                if (isPositiveMethod && isNegOrBnd) {
                    continue;
                }
                if (isNegativeMethod && !isNegOrBnd) {
                    continue;
                }

                if (!matchedMaster.isEmpty()) {
                    boolean inMatchedMaster = matchedMaster.stream().anyMatch(m -> tcId.equalsIgnoreCase(m.getTestcaseid()));
                    if (!inMatchedMaster) {
                        continue;
                    }
                }

                MasterTestData tcMaster = matchedMaster.stream()
                        .filter(m -> tcId.equalsIgnoreCase(m.getTestcaseid()))
                        .findFirst()
                        .orElse(new MasterTestData(testMethodName, "Vendor Master", 0, "", tcId, 1));

                VendorGeneralInformation general = generals.stream()
                        .filter(g -> tcId.equalsIgnoreCase(g.getTestCaseId()))
                        .findFirst()
                        .orElse(VendorGeneralInformation.builder().testCaseId(tcId).build());

                VendorProcurementSettings procurement = procurements.stream()
                        .filter(p -> tcId.equalsIgnoreCase(p.getTestCaseId()))
                        .findFirst()
                        .orElse(VendorProcurementSettings.builder().testCaseId(tcId).build());

                VendorFinanceSettings finance = finances.stream()
                        .filter(f -> tcId.equalsIgnoreCase(f.getTestCaseId()))
                        .findFirst()
                        .orElse(VendorFinanceSettings.builder().testCaseId(tcId).build());

                VendorSalesSettings sale = sales.stream()
                        .filter(s -> tcId.equalsIgnoreCase(s.getTestCaseId()))
                        .findFirst()
                        .orElse(VendorSalesSettings.builder().testCaseId(tcId).build());

                MergedProcurementVendorData rowData = MergedProcurementVendorData.builder()
                        .masterTestData(tcMaster)
                        .headerInformation(header)
                        .generalInformation(general)
                        .procurementSettings(procurement)
                        .salesSettings(sale)
                        .financeSettings(finance)
                        .scenarioType(scenario)
                        .build();

                int invocations = tcMaster.getInvocationcount() != null ? tcMaster.getInvocationcount() : 1;
                for (int i = 0; i < invocations; i++) {
                    mergedList.add(rowData);
                }
            }
        } catch (Exception multiSheetEx) {
            Log.info("[ExcelVendorDataSource] Multi-sheet read bypassed ({}), falling back to single-sheet VendorRow", multiSheetEx.getMessage());
            // Fallback: read legacy single-sheet Vendor.xlsx
            try {
                List<VendorRow> rows = use(XlsxReader.class)
                        .withTarget(VendorRow.class)
                        .withSource(vendorExcelPath)
                        .read()
                        .toList();

                String scenarioFilter = System.getProperty("vendor.scenario");
                boolean isPositiveMethod = "createVendor".equalsIgnoreCase(testMethodName);
                boolean isNegativeMethod = "createVendorNegativeBoundary".equalsIgnoreCase(testMethodName);

                for (VendorRow row : rows) {
                    String tcId = row != null ? row.getTestCaseId() : "";

                    // Scenario filter support (-Dvendor.scenario=<NAME>)
                    if (scenarioFilter != null && !scenarioFilter.isBlank()) {
                        boolean matchesFilter = tcId.equalsIgnoreCase(scenarioFilter.trim())
                                || (row != null && row.getVendorName() != null && row.getVendorName().equalsIgnoreCase(scenarioFilter.trim()));
                        if (!matchesFilter) {
                            continue;
                        }
                    }

                    // Filter by test method scope and map to concrete VendorScenarioType (VR-05)
                    VendorScenarioType scenario = resolveScenarioType(tcId, isPositiveMethod);
                    boolean isNegOrBnd = scenario.isNegative() || scenario.name().startsWith("BOUND_") || scenario.name().startsWith("INLINE_");
                    if (isPositiveMethod && isNegOrBnd) {
                        continue;
                    }
                    if (isNegativeMethod && !isNegOrBnd) {
                        continue;
                    }

                    if (!matchedMaster.isEmpty()) {
                        boolean inMatchedMaster = matchedMaster.stream().anyMatch(m -> tcId.equalsIgnoreCase(m.getTestcaseid()));
                        if (!inMatchedMaster) {
                            continue;
                        }
                    }

                    MergedProcurementVendorData d = MergedProcurementVendorData.fromRow(row);
                    d.setScenarioType(scenario);
                    if (d.getHeaderInformation() != null && d.getHeaderInformation().getVendorId() != null) {
                        d.getHeaderInformation().setVendorId(
                                SubLedgerIdGenerator.resolveId(d.getHeaderInformation().getVendorId(), SubLedgerDomain.VENDOR));
                    }
                    MasterTestData m = matchedMaster.stream()
                            .filter(tc -> row.getTestCaseId().equalsIgnoreCase(tc.getTestcaseid()))
                            .findFirst()
                            .orElse(new MasterTestData(testMethodName, "Vendor Master", 0, "", row.getTestCaseId(), 1));
                    d.setMasterTestData(m);
                    mergedList.add(d);
                }
            } catch (Exception singleSheetEx) {
                Log.error("[ExcelVendorDataSource] Failed to load Vendor Excel: " + singleSheetEx.getMessage(), singleSheetEx);
                throw new RuntimeException(singleSheetEx);
            }
        }

        return TestDataSource.stampInvocations(mergedList);
    }

    /**
     * Resolves the {@link VendorScenarioType} corresponding to an Excel row's test case ID (VR-05).
     * Prevents defaulting to incorrect scenarios or treating boundary passes as negative failures.
     */
    public static VendorScenarioType resolveScenarioType(String tcId, boolean isPositiveMethod) {
        if (tcId == null || tcId.isBlank()) {
            if (isPositiveMethod) {
                return VendorScenarioType.POSITIVE_ALL_FIELDS;
            }
            throw new IllegalStateException("Cannot resolve VendorScenarioType for blank test case ID in negative/boundary method");
        }
        String clean = tcId.trim().toUpperCase();

        for (VendorScenarioType s : VendorScenarioType.values()) {
            if (clean.equals(s.name())) {
                return s;
            }
        }

        if (clean.contains("DUPLICATE") || clean.contains("DUP")) {
            return VendorScenarioType.NEGATIVE_UI_MANDATORY_DUPLICATE_ID;
        }
        if (clean.contains("BLANK_ID") || clean.contains("NEG_ID") || clean.contains("NEG-01")) {
            return VendorScenarioType.NEGATIVE_UI_MANDATORY_BLANK_ID;
        }
        if (clean.contains("BLANK_NAME") || clean.contains("NEG_NAME")) {
            return VendorScenarioType.NEGATIVE_UI_MANDATORY_BLANK_NAME;
        }
        if (clean.contains("BLANK_CLASS") || clean.contains("NEG_CLASS")) {
            return VendorScenarioType.NEGATIVE_UI_MANDATORY_BLANK_CLASS;
        }
        if (clean.contains("BLANK_AR") || clean.contains("BLANK_LEDGER") || clean.contains("NEG_LEDGER")) {
            return VendorScenarioType.NEGATIVE_UI_MANDATORY_BLANK_AR_AP_LEDGER;
        }
        if (clean.contains("PAN")) {
            return VendorScenarioType.NEGATIVE_BUSINESS_MANDATORY_INVALID_PAN;
        }
        if (clean.contains("GSTIN")) {
            return VendorScenarioType.NEGATIVE_BUSINESS_MANDATORY_INVALID_GSTIN;
        }
        if (clean.contains("TDS_NO_SOURCE") || clean.contains("TDS_SOURCE") || clean.contains("NEG_TDS")) {
            return VendorScenarioType.NEGATIVE_BUSINESS_MANDATORY_TDS_NO_SOURCE;
        }
        if (clean.contains("MAX_LEN_NAME") || clean.contains("MAX_NAME")) {
            return VendorScenarioType.BOUNDARY_ALL_FIELDS_MAX_LEN_NAME;
        }
        if (clean.contains("MAX_LEN_ID") || clean.contains("MAX_ID") || clean.contains("BND_ID")) {
            return VendorScenarioType.BOUNDARY_ALL_FIELDS_MAX_LEN_ID;
        }
        if (clean.contains("EMAIL") || clean.contains("INLINE_EMAIL")) {
            return VendorScenarioType.INLINE_TAB_FULL_GENERAL_EMAIL_FORMAT;
        }
        if (clean.contains("TDS_194Q")) {
            return VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_TDS_194Q;
        }
        if (clean.contains("GST_UNREG") || clean.contains("UNREGISTERED")) {
            return VendorScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY_GST_UNREGISTERED;
        }
        if (clean.contains("GST_REG") || clean.contains("REGISTERED")) {
            return VendorScenarioType.POSITIVE_BUSINESS_MANDATORY_GST_REGISTERED;
        }
        if (clean.contains("SHIPPING") || clean.contains("COPY_BILLING")) {
            return VendorScenarioType.POSITIVE_TAB_FULL_GENERAL_SHIPPING_COPY_BILLING;
        }
        if (clean.contains("MANDATORY")) {
            return VendorScenarioType.POSITIVE_UI_AND_BUSINESS_MANDATORY;
        }
        if (clean.startsWith("PRC-VENDOR-ADD-POS") || clean.startsWith("PRC-VENDOR-ADD-01")) {
            return VendorScenarioType.POSITIVE_ALL_FIELDS;
        }

        if (isPositiveMethod) {
            return VendorScenarioType.POSITIVE_ALL_FIELDS;
        }
        throw new IllegalStateException("Unmapped Excel scenario for test case: " + tcId);
    }
}
