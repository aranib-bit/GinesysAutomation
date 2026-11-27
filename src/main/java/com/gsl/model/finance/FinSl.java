package com.gsl.model.finance;

import lombok.Data;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

/**
 * Maps to finsl — Sub-Ledger master table.
 * Each entry represents a Sundry Debtor / Creditor account under a parent GL
 * (glcode).
 *
 * <p>
 * {@code clscode} links to {@code admcls.clscode} to identify the SL
 * classification type.
 * {@code cmpcode}: {@code 1} = system-defined, {@code 0} = user-defined
 * (mirrors admcls.cmpcode).
 */
@Data
public class FinSl {

    /** Primary key. */
    private long slcode;
    private String slid;
    private String slname;

    /**
     * FK → {@code fingl.glcode} — the parent Sundry Debtors/Creditors master GL
     * this SL rolls up to.
     */
    private long glcode; // Parent GL — Sundry Debtors or Sundry Creditors master GL

    /**
     * FK → {@link AdmCls#getClscode()} — this SL's classification type
     * (Customer/Supplier/etc).
     */
    private long clscode; // FK → admcls.clscode (SL classification type)

    /**
     * {@code 1} = system-defined, {@code 0} = user-defined — mirrors
     * {@link AdmCls#getCmpcode()}.
     */
    private int cmpcode; // 1 = system-defined, 0 = user-defined

    /** {@code 'Y'} = TDS applicable for this SL, {@code 'N'} = not applicable. */
    @ColumnName("tds_app")
    private String tdsApplicable; // 'Y' = TDS applicable, 'N' = not applicable

    @ColumnName("clstype")
    private String clsType;

    @ColumnName("ext")
    private String ext;

    @ColumnName("abbre")
    private String alias;

    @ColumnName("pan")
    private String pan;

    @ColumnName("cp_category_code")
    private String cpCategoryCode;

    @ColumnName("cp_gstin_no")
    private String cpGstinNo;

    @ColumnName("companytype")
    private String cpType;

    @ColumnName("industrytype")
    private String indType;

    @ColumnName("bcp")
    private String bcp;

    @ColumnName("bph1")
    private String bmobile;

    @ColumnName("bctname")
    private String bcity;

    @ColumnName("baddr")
    private String baddr;

    @ColumnName("bpin")
    private String bpin;

    @ColumnName("fintradegrp_code")
    private Long finTradeGrpCode;

    @ColumnName("purtermmain_code")
    private Long purTermMainCode;

    @ColumnName("admcmptax_code")
    private Long admCmpTaxCode;

    @ColumnName("purchase_glcode")
    private Long purchaseGlCode;

    @ColumnName("tdssrccode")
    private Long tdsSrcCode;

    @ColumnName("tdscategory")
    private String tdsCategory;

    @ColumnName("bdist")
    private String bdist;

    @ColumnName("bemail")
    private String bemail;

    @ColumnName("bwebsite")
    private String bwebsite;

    @ColumnName("rem")
    private String rem;

    @ColumnName("product")
    private String product;

    @ColumnName("brand")
    private String brand;

    @ColumnName("slowner")
    private String slowner;

    @ColumnName("cinno")
    private String cinno;

    @ColumnName("cp_gstin_state_code")
    private String cpGstinStateCode;

    @ColumnName("bankname")
    private String bankname;

    @ColumnName("bankaccountno")
    private String bankaccountno;

    @ColumnName("bankifccode")
    private String bankifccode;

    @ColumnName("bankmicrcode")
    private String bankmicrcode;

    @ColumnName("bankrtgscode")
    private String bankrtgscode;

    @ColumnName("chqlabel")
    private String chqlabel;

    @ColumnName("default_markup")
    private Double defaultMarkup;

    @ColumnName("round_off_markup")
    private Double roundOffMarkup;

    @ColumnName("limit")
    private String limitMultiples;

    @ColumnName("default_markup_wsp")
    private Double defaultMarkupWsp;

    @ColumnName("round_off_markup_wsp")
    private Double roundOffMarkupWsp;

    @ColumnName("limit_wsp")
    private String limitWspMultiples;

    @ColumnName("pricetype")
    private String priceType;

    @ColumnName("purformcode")
    private Long purFormCode;

    @ColumnName("due_date_basis")
    private String dueDateBasis;

    @ColumnName("whether_consignment")
    private String whetherConsignment;

    @ColumnName("pur_duedays")
    private Long purDueDays;

    @ColumnName("pur_delivery_buffer_days")
    private Long purDeliveryBufferDays;

    @ColumnName("po_order_limit")
    private Double poOrderLimit;

    @ColumnName("lgt_appl")
    private String lgtAppl;

    @ColumnName("gatein_appl")
    private String gateInAppl;

    @ColumnName("saltermcode")
    private Long salTermCode;

    @ColumnName("crdays")
    private Long crDays;

    @ColumnName("cramt")
    private Double crAmt;
}
