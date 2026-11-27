package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;
import com.gsl.enums.TestDataSourceMode;
import com.gsl.testdata.dto.MergedFinanceLedgerData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.TestDataSource;
import com.gsl.utils.dataprovider.source.finance.ApiLedgerDataSource;
import com.gsl.utils.dataprovider.source.finance.DbLedgerDataSource;
import com.gsl.utils.dataprovider.source.finance.ExcelLedgerDataSource;
import io.github.sskorol.core.DataSupplier;
import one.util.streamex.StreamEx;

import java.lang.reflect.Method;
import java.util.List;

/**
 * TestNG DataSupplier router for Finance -> Ledger creation tests.
 * Supports all three {@link TestDataSourceMode} values explicitly with no default fallback:
 * {@code EXCEL}, {@code DB}, and {@code API}.
 */
public final class MergedFinanceLedgerDataSupplier {

    private MergedFinanceLedgerDataSupplier() {}

    @DataSupplier(name = "ledgerDataSupplier", flatMap = true)
    public static StreamEx<MergedFinanceLedgerData> getLedgerData(Method method) {
        String source = ConfigFactory.getConfig().testDataSource();
        TestDataSourceMode mode = TestDataSourceMode.from(source);
        TestDataSource<MergedFinanceLedgerData> dataSource = switch (mode) {
            case EXCEL -> new ExcelLedgerDataSource();
            case DB -> new DbLedgerDataSource();
            case API -> new ApiLedgerDataSource();
        };
        List<MergedFinanceLedgerData> list = dataSource.load(method.getName());
        Log.info("[MergedFinanceLedgerDataSupplier] source={}, emitting {} Ledger scenario row(s) for '{}'",
                mode, list.size(), method.getName());
        return StreamEx.of(list);
    }
}
