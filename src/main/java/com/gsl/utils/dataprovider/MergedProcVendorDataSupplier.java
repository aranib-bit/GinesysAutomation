package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;
import com.gsl.enums.TestDataSourceMode;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.TestDataSource;
import com.gsl.utils.dataprovider.source.procurement.ApiVendorDataSource;
import com.gsl.utils.dataprovider.source.procurement.DbVendorDataSource;
import com.gsl.utils.dataprovider.source.procurement.ExcelVendorDataSource;
import io.github.sskorol.core.DataSupplier;
import one.util.streamex.StreamEx;

import java.lang.reflect.Method;
import java.util.List;

/**
 * DataSupplier router for Procurement Vendor tests — delegates to the configured data source
 * strategy, mirroring {@link MergedFinApVoucherDataSupplier}:
 * <ul>
 *   <li>{@code testdata.source=EXCEL} (default) → {@link ExcelVendorDataSource}</li>
 *   <li>{@code testdata.source=DB}              → {@link DbVendorDataSource}</li>
 *   <li>{@code testdata.source=API}             → {@link ApiVendorDataSource}</li>
 * </ul>
 */
public class MergedProcVendorDataSupplier {

    @DataSupplier(name = "dataSupplier", flatMap = true)
    public StreamEx<MergedProcurementVendorData> dataSupplier(Method method) {
        String source = ConfigFactory.getConfig().testDataSource();
        TestDataSourceMode sourceMode = TestDataSourceMode.from(source);
        Log.info("[MergedProcVendorDataSupplier] testdata.source={}, method={}", source, method.getName());

        TestDataSource<MergedProcurementVendorData> loader = switch (sourceMode) {
            case DB -> new DbVendorDataSource();
            case API -> new ApiVendorDataSource();
            default -> new ExcelVendorDataSource();
        };

        try {
            List<MergedProcurementVendorData> scenarios = loader.load(method.getName());
            Log.info("[MergedProcVendorDataSupplier] Emitting {} Vendor scenario row(s) for '{}'",
                    scenarios.size(), method.getName());
            return StreamEx.of(scenarios);
        } catch (org.testng.SkipException se) {
            throw se;
        } catch (UnsupportedOperationException uoe) {
            throw uoe;
        } catch (Exception e) {
            throw new RuntimeException("Could not load vendor test data from configured source=" + source, e);
        }
    }
}
