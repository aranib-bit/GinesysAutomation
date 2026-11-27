package com.gsl.testdata.Procurement.Setup.Vendor;

import com.gsl.pages.enums.master.OverdueActionOption;
import com.gsl.testdata.annotations.Mandatory;
import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Test-data model for Vendor Master "Production" tab (Manufacturing Settings).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Sheet(name = "Production")
public class VendorProductionSettings {

    @Mandatory
    @Column(name = "TestCaseID")
    private String testCaseId;

    @Column(name = "Allow Manufacturing Unit Stock Point Selection")
    @Builder.Default
    private boolean allowMfgUnitStockPoint = false;

    @Column(name = "Maximum Overdue Days")
    @Builder.Default
    private String maxOverdueDays = "0";

    @Column(name = "Overdue Action")
    @Builder.Default
    private OverdueActionOption overdueAction = OverdueActionOption.NO_RESTRICTION;
}
