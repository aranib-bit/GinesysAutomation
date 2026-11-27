package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;
import com.gsl.enums.TestDataSourceMode;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.Log;
import com.gsl.utils.dataprovider.source.TestDataSource;
import com.gsl.utils.dataprovider.source.procurement.ApiVendorDataSource;
import com.gsl.utils.dataprovider.source.procurement.DbVendorDataSource;
import io.github.sskorol.core.DataSupplier;
import one.util.streamex.StreamEx;

import java.lang.reflect.Method;
import java.util.List;

/**
 * DataSupplier for {@code CreateVendorConditionalFields}: emits one placeholder per scenario in
 * {@link com.gsl.utils.dataprovider.fixture.master.VendorFixtureFactory} for the test method. The scenario
 * data itself is rule-built ({@code DependentFieldRule}) by {@code VendorTemplateLoader} at execution time.
 *
 * <p>Known gaps (reported, not hidden):
 * <ul>
 *   <li>EXCEL: no Excel-row source exists for these scenarios; the rule-built templates still need live
 *       master references, so EXCEL resolves through the same placeholder path as DB.</li>
 *   <li>API: the Vendor WebAPI source is not implemented ({@link ApiVendorDataSource} throws).</li>
 * </ul>
 */
public class MergedVendorConditionalDataSupplier {

    @DataSupplier(name = "dataSupplier", flatMap = true)
    public StreamEx<MergedProcurementVendorData> dataSupplier(Method method) {
        String source = ConfigFactory.getConfig().testDataSource();
        TestDataSourceMode mode = TestDataSourceMode.from(source);
        Log.info("[MergedVendorConditionalDataSupplier] testdata.source={}, method={}", source, method.getName());

        TestDataSource<MergedProcurementVendorData> loader = switch (mode) {
            case DB, EXCEL -> new DbVendorDataSource();
            case API -> new ApiVendorDataSource();
        };

        List<MergedProcurementVendorData> scenarios = loader.load(method.getName());
        Log.info("[MergedVendorConditionalDataSupplier] Emitting {} scenario row(s) for '{}'",
                scenarios.size(), method.getName());
        return StreamEx.of(scenarios);
    }
}
