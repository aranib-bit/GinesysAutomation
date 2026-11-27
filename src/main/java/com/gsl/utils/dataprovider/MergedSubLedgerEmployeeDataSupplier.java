package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;
import com.gsl.testdata.dto.MergedSubLedgerEmployeeData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.TestDataSource;
import com.gsl.utils.dataprovider.source.finance.DbSubLedgerEmployeeDataSource;
import io.github.sskorol.core.DataSupplier;
import one.util.streamex.StreamEx;

import java.lang.reflect.Method;
import java.util.List;

/**
 * DataSupplier router for Sub Ledger - Employees tests — delegates to {@link DbSubLedgerEmployeeDataSource}.
 */
public class MergedSubLedgerEmployeeDataSupplier {

    @DataSupplier(name = "subLedgerEmployeeDataSupplier", flatMap = true)
    public StreamEx<MergedSubLedgerEmployeeData> subLedgerEmployeeDataSupplier(Method method) {
        String source = ConfigFactory.getConfig().testDataSource();
        Log.info("[MergedSubLedgerEmployeeDataSupplier] testdata.source={}, method={}", source, method.getName());

        TestDataSource<MergedSubLedgerEmployeeData> loader = new DbSubLedgerEmployeeDataSource();

        try {
            List<MergedSubLedgerEmployeeData> scenarios = loader.load(method.getName());
            Log.info("[MergedSubLedgerEmployeeDataSupplier] Emitting {} Sub Ledger Employee scenario row(s) for '{}'",
                    scenarios.size(), method.getName());
            return StreamEx.of(scenarios);
        } catch (org.testng.SkipException se) {
            throw se;
        } catch (Throwable e) {
            Log.error("[MergedSubLedgerEmployeeDataSupplier] Failed loading Sub Ledger Employee test data: {}", e.getMessage(), e);
            throw new RuntimeException("Could not load Sub Ledger Employee test data from " + source, e);
        }
    }
}
