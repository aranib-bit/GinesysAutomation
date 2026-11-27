package com.gsl.validation.db.master;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.testdata.dto.SubLedgerData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Context payload passed to {@link SubLedgerDbValidator} for database validation.
 * Parallels {@code VoucherDbContext} in the Finance domain.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubLedgerDbContext {

    private SubLedgerDomain domain;
    private String slid;
    private String slcode;
    private SubLedgerData testData;
    private LocalDateTime saveStartTime;
}
