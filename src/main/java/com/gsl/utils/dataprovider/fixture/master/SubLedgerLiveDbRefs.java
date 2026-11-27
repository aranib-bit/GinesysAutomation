package com.gsl.utils.dataprovider.fixture.master;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Carrier for live reference values fetched from the database
 * used when generating Sub-Ledger test data fixtures in DB mode.
 * Parallels {@code ApVoucherLiveDbRefs} / {@code ArVoucherLiveDbRefs}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubLedgerLiveDbRefs {

    // ─── Classification & Ledgers ─────────────────────────────────────────────
    @Builder.Default
    private String classCode = "SUPPLIER";
    @Builder.Default
    private String className = "SUPPLIER";
    @Builder.Default
    private String arApLedgerCode = "1001";
    @Builder.Default
    private String arApLedgerName = "SUNDRY CREDITORS";
    @Builder.Default
    private String transporterName = null;
    @Builder.Default
    private String agentName = null;

    // ─── Location & Address ───────────────────────────────────────────────────
    @Builder.Default
    private String address = "123 Commercial Boulevard, Suite 400";
    @Builder.Default
    private String city = "KOLKATA";
    @Builder.Default
    private String state = "WEST BENGAL";
    @Builder.Default
    private String pincode = "700001";

    // ─── Procurement Settings ─────────────────────────────────────────────────
    @Builder.Default
    private String taxRegion = "Intrastate";
    @Builder.Default
    private String tradeGroup = "GST Trade Group";
    @Builder.Default
    private String purchaseTerm = "Immediate";
    @Builder.Default
    private String poCurrency = "Rupees";
    @Builder.Default
    private String purchaseGlCode = "2001";
    @Builder.Default
    private String purchaseGlName = "PURCHASE ACCOUNT";
    @Builder.Default
    private String purchaseReturnGlName = null;

    // ─── Sales Settings ───────────────────────────────────────────────────────
    @Builder.Default
    private String salesTerm = null;
    @Builder.Default
    private String salesForm = null;
    @Builder.Default
    private String priceListName = null;
    @Builder.Default
    private String creditRating = null;
    @Builder.Default
    private String salesLedgerName = null;
    @Builder.Default
    private String salesReturnLedgerName = null;

    // ─── Statutory & TDS ──────────────────────────────────────────────────────
    @Builder.Default
    private String panNo = "AABCB1234D";
    @Builder.Default
    private String gstinNo = "";
    @Builder.Default
    private String gstCategory = "Unregistered";
    @Builder.Default
    private String tdsSection = "194Q";
    @Builder.Default
    private String tdsSource = "COMPANY";

    // ─── Organization Unit ────────────────────────────────────────────────────
    @Builder.Default
    private String siteCode = "1";
    @Builder.Default
    private String existingSlid = null;

    // ─── DB Gathering Log ─────────────────────────────────────────────────────
    @Builder.Default
    private java.util.List<String> dbGatheringLog = new java.util.ArrayList<>();

    public void addLog(String log) {
        if (dbGatheringLog == null) {
            dbGatheringLog = new java.util.ArrayList<>();
        }
        dbGatheringLog.add(log);
    }
}
