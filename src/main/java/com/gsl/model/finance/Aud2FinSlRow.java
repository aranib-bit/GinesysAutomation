package com.gsl.model.finance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Model representing a row from aud2_finsl joined with aud2_transaction for audit and save-time validation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Aud2FinSlRow {
    private Long transactionId;
    private String action;
    private String actionSubtype;
    private Long slcode;
    private String slid;
    private LocalDateTime transactionDate;
}
