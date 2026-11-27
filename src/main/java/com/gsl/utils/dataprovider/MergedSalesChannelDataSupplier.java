package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;
import com.gsl.testdata.dto.MergedSalesChannelData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.TestDataSource;
import com.gsl.utils.dataprovider.source.sales.DbChannelDataSource;
import io.github.sskorol.core.DataSupplier;
import one.util.streamex.StreamEx;

import java.lang.reflect.Method;
import java.util.List;

/**
 * DataSupplier router for Sales Channel tests — delegates to {@link DbChannelDataSource}.
 */
public class MergedSalesChannelDataSupplier {

    @DataSupplier(name = "channelDataSupplier", flatMap = true)
    public StreamEx<MergedSalesChannelData> channelDataSupplier(Method method) {
        String source = ConfigFactory.getConfig().testDataSource();
        Log.info("[MergedSalesChannelDataSupplier] testdata.source={}, method={}", source, method.getName());

        TestDataSource<MergedSalesChannelData> loader = new DbChannelDataSource();

        try {
            List<MergedSalesChannelData> scenarios = loader.load(method.getName());
            Log.info("[MergedSalesChannelDataSupplier] Emitting {} Channel scenario row(s) for '{}'",
                    scenarios.size(), method.getName());
            return StreamEx.of(scenarios);
        } catch (org.testng.SkipException se) {
            throw se;
        } catch (Throwable e) {
            Log.error("[MergedSalesChannelDataSupplier] Failed loading Channel test data: {}", e.getMessage(), e);
            throw new RuntimeException("Could not load Channel test data from " + source, e);
        }
    }
}
