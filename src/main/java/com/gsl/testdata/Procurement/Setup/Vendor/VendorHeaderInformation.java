package com.gsl.testdata.Procurement.Setup.Vendor;

import com.gsl.testdata.annotations.Mandatory;
import io.github.sskorol.data.Column;
import io.github.sskorol.data.Sheet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Test-data model for Vendor Master Header information (top panel).
 * Contains primary identifiers: Vendor ID, Vendor Name, Alias.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Sheet(name = "Header")
public class VendorHeaderInformation {

    @Mandatory
    @Column(name = "TestCaseID")
    private String testCaseId;

    @Mandatory
    @Column(name = "Vendor ID")
    private String vendorId;

    @Mandatory
    @Column(name = "Vendor Name")
    private String vendorName;

    @Column(name = "Alias")
    private String alias;
}
