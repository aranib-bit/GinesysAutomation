package com.gsl.utils.dataprovider.fixture.master;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Live DB reference values for Finance -> Ledger creation tests.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LedgerLiveDbRefs {
    private String groupName;
    private String city;
    private String siteName;
    private String tdsSource;
    @Builder.Default
    private List<String> dbGatheringLog = new ArrayList<>();
}
