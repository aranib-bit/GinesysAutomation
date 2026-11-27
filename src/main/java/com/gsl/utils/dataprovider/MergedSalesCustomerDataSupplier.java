package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;
import com.gsl.testdata.dto.MergedSalesCustomerData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.TestDataSource;
import com.gsl.utils.dataprovider.source.sales.DbCustomerDataSource;
import io.github.sskorol.core.DataSupplier;
import one.util.streamex.StreamEx;

import java.lang.reflect.Method;
import java.util.List;

/**
 * DataSupplier router for Sales Customer tests — delegates to {@link DbCustomerDataSource}.
 */
public class MergedSalesCustomerDataSupplier {

    @DataSupplier(name = "customerDataSupplier", flatMap = true)
    public StreamEx<MergedSalesCustomerData> customerDataSupplier(Method method) {
        String source = ConfigFactory.getConfig().testDataSource();
        Log.info("[MergedSalesCustomerDataSupplier] testdata.source={}, method={}", source, method.getName());

        TestDataSource<MergedSalesCustomerData> loader = new DbCustomerDataSource();

        try {
            List<MergedSalesCustomerData> scenarios = loader.load(method.getName());
            Log.info("[MergedSalesCustomerDataSupplier] Emitting {} Customer scenario row(s) for '{}'",
                    scenarios.size(), method.getName());
            return StreamEx.of(scenarios);
        } catch (org.testng.SkipException se) {
            throw se;
        } catch (Throwable e) {
            Log.error("[MergedSalesCustomerDataSupplier] Failed loading Customer test data: {}", e.getMessage(), e);
            throw new RuntimeException("Could not load customer test data from " + source, e);
        }
    }
}
