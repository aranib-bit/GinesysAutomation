package com.gsl.utils.dataprovider.fixture.master;

import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.finance.LazyLoaders;
import com.gsl.utils.dataprovider.source.procurement.DbVendorDataSource;

/**
 * Test-time resolution of a Sub-Ledger / Vendor Create placeholder.
 * Parallels
 * {@link com.gsl.utils.dataprovider.source.finance.ApVoucherLazyLoader}.
 */
public final class SubLedgerLazyLoader {

    private SubLedgerLazyLoader() {
    }

    /**
     * Resolves a Vendor Create placeholder into fresh test data for execution.
     * In DB mode, queries live DB masters and generates clean, isolated vendor
     * records.
     *
     * @param placeholder the thin placeholder emitted by
     *                    {@link DbVendorDataSource#load}
     * @param methodName  the calling test method name
     * @return fully populated {@link MergedProcurementVendorData} ready for UI
     *         execution
     */
    public static MergedProcurementVendorData forVendorScenario(
            MergedProcurementVendorData placeholder, String methodName) {
        if (placeholder == null || placeholder.getScenarioType() == null) {
            return placeholder;
        }
        return LazyLoaders.route(
                () -> com.gsl.utils.dataprovider.source.procurement.ApiVendorDataSource
                        .loadFreshForScenario(placeholder, methodName),
                () -> DbVendorDataSource.loadFreshForScenario(placeholder, methodName));
    }

    /**
     * Resolves a Customer Create placeholder into fresh test data for execution.
     *
     * @param placeholder the thin placeholder emitted by
     *                    {@link com.gsl.utils.dataprovider.source.sales.DbCustomerDataSource#load}
     * @param methodName  the calling test method name
     * @return fully populated {@link com.gsl.testdata.dto.MergedSalesCustomerData}
     *         ready for UI execution
     */
    public static com.gsl.testdata.dto.MergedSalesCustomerData forCustomerScenario(
            com.gsl.testdata.dto.MergedSalesCustomerData placeholder, String methodName) {
        if (placeholder == null || placeholder.getScenarioType() == null) {
            return placeholder;
        }
        return LazyLoaders.route(
                () -> com.gsl.utils.dataprovider.source.sales.DbCustomerDataSource.loadFreshForScenario(placeholder,
                        methodName),
                () -> com.gsl.utils.dataprovider.source.sales.DbCustomerDataSource.loadFreshForScenario(placeholder,
                        methodName));
    }

    /**
     * Resolves a Sub Ledger - Others Create placeholder into fresh test data for
     * execution.
     */
    public static com.gsl.testdata.dto.MergedSubLedgerOtherData forSubLedgerOtherScenario(
            com.gsl.testdata.dto.MergedSubLedgerOtherData placeholder, String methodName) {
        if (placeholder == null || placeholder.getScenarioType() == null) {
            return placeholder;
        }
        return LazyLoaders.route(
                () -> com.gsl.utils.dataprovider.source.finance.DbSubLedgerOtherDataSource
                        .loadFreshForScenario(placeholder, methodName),
                () -> com.gsl.utils.dataprovider.source.finance.DbSubLedgerOtherDataSource
                        .loadFreshForScenario(placeholder, methodName));
    }

    /**
     * Resolves a Sub Ledger - Employees Create placeholder into fresh test data for
     * execution.
     */
    public static com.gsl.testdata.dto.MergedSubLedgerEmployeeData forSubLedgerEmployeeScenario(
            com.gsl.testdata.dto.MergedSubLedgerEmployeeData placeholder, String methodName) {
        if (placeholder == null || placeholder.getScenarioType() == null) {
            return placeholder;
        }
        return LazyLoaders.route(
                () -> com.gsl.utils.dataprovider.source.finance.DbSubLedgerEmployeeDataSource
                        .loadFreshForScenario(placeholder, methodName),
                () -> com.gsl.utils.dataprovider.source.finance.DbSubLedgerEmployeeDataSource
                        .loadFreshForScenario(placeholder, methodName));
    }

    /**
     * Resolves a Channel Create placeholder into fresh test data for execution.
     */
    public static com.gsl.testdata.dto.MergedSalesChannelData forChannelScenario(
            com.gsl.testdata.dto.MergedSalesChannelData placeholder, String methodName) {
        if (placeholder == null || placeholder.getScenarioType() == null) {
            return placeholder;
        }
        return LazyLoaders.route(
                () -> com.gsl.utils.dataprovider.source.sales.DbChannelDataSource.loadFreshForScenario(placeholder,
                        methodName),
                () -> com.gsl.utils.dataprovider.source.sales.DbChannelDataSource.loadFreshForScenario(placeholder,
                        methodName));
    }
}
