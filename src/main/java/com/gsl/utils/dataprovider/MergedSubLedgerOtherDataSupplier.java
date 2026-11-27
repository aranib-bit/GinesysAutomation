package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;
import com.gsl.testdata.dto.MergedSubLedgerOtherData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.TestDataSource;
import com.gsl.utils.dataprovider.source.finance.DbSubLedgerOtherDataSource;
import io.github.sskorol.core.DataSupplier;
import one.util.streamex.StreamEx;

import java.lang.reflect.Method;
import java.util.List;

/**
 * DataSupplier router for Sub Ledger - Others tests — delegates to {@link DbSubLedgerOtherDataSource}.
 */
public class MergedSubLedgerOtherDataSupplier {

    @DataSupplier(name = "subLedgerOtherDataSupplier", flatMap = true)
    public StreamEx<MergedSubLedgerOtherData> subLedgerOtherDataSupplier(Method method) {
        String source = ConfigFactory.getConfig().testDataSource();
        Log.info("[MergedSubLedgerOtherDataSupplier] testdata.source={}, method={}", source, method.getName());

        TestDataSource<MergedSubLedgerOtherData> loader = new DbSubLedgerOtherDataSource();

        try {
            List<MergedSubLedgerOtherData> scenarios = loader.load(method.getName());
            Log.info("[MergedSubLedgerOtherDataSupplier] Emitting {} Sub Ledger Other scenario row(s) for '{}'",
                    scenarios.size(), method.getName());
            return StreamEx.of(scenarios);
        } catch (org.testng.SkipException se) {
            throw se;
        } catch (Throwable e) {
            Log.error("[MergedSubLedgerOtherDataSupplier] Failed loading Sub Ledger Other test data: {}", e.getMessage(), e);
            throw new RuntimeException("Could not load Sub Ledger Other test data from " + source, e);
        }
    }
}
