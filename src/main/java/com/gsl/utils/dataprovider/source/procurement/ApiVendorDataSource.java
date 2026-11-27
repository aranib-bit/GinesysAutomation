package com.gsl.utils.dataprovider.source.procurement;

import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.dataprovider.source.TestDataSource;

import java.util.List;

/**
 * API data source for Procurement Vendor Master creation ({@code CreateVendor}).
 *
 * <p>The Ginesys WebAPI endpoint for Vendor Master creation is not yet integrated.
 * This class throws {@link UnsupportedOperationException} to prevent tests from executing
 * against live environments with fabricated mock references (see VR-06).
 */
public class ApiVendorDataSource implements TestDataSource<MergedProcurementVendorData> {

    @Override
    public List<MergedProcurementVendorData> load(String testMethodName) {
        throw new UnsupportedOperationException(
                "Vendor WebAPI data source is not yet implemented — use testdata.source=DB or EXCEL.");
    }

    public static MergedProcurementVendorData loadFreshForScenario(
            MergedProcurementVendorData placeholder, String methodName) {
        throw new UnsupportedOperationException(
                "Vendor WebAPI data source is not yet implemented — use testdata.source=DB or EXCEL.");
    }
}
