package com.gsl.database.dao.finance;

import com.gsl.model.finance.FinSl;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.List;

/**
 * DAO for finsl — Sub-Ledger master table (see {@link FinSl} for column
 * meanings).
 */
@RegisterBeanMapper(FinSl.class)
public interface FinSlDao {

    /**
     * Use when slid is provided in test data.
     */
    @SqlQuery("SELECT slcode, slid, slname, glcode, clscode, cmpcode, tds_app FROM finsl WHERE slname = :slname AND slid = :slid")
    FinSl findBySlnameAndSlid(@Bind("slname") String slname, @Bind("slid") String slid);

    /**
     * Use when slid is not provided — expects a unique match on slname.
     */
    @SqlQuery("SELECT slcode, slid, slname, glcode, clscode, cmpcode, tds_app FROM finsl WHERE slname = :slname")
    List<FinSl> findBySlname(@Bind("slname") String slname);

    /**
     * Reverse lookup — used by Edit/Delete DataSources to resolve slname + slid
     * from a finvchdet.slcode value.
     */
    @SqlQuery("SELECT slcode, slid, slname, glcode, clscode, cmpcode, tds_app FROM finsl WHERE slcode = :slcode")
    FinSl findBySlcode(@Bind("slcode") long slcode);

    /**
     * Returns all finsl rows matching the given tds_app value.
     * Use {@code "Y"} to find TDS-applicable vendor SLs, {@code "N"} for
     * non-applicable.
     */
    @SqlQuery("SELECT slcode, slid, slname, glcode, clscode, cmpcode, tds_app FROM finsl WHERE tds_app = :tdsApplicable")
    List<FinSl> findByTdsApplicable(@Bind("tdsApplicable") String tdsApplicable);

    /**
     * Finds Sub-Ledger record by slid.
     */
    @SqlQuery("SELECT s.slcode, s.slid, s.slname, s.glcode, s.clscode, s.cmpcode, s.tds_app AS tdsApplicable, c.clstype AS clsType, s.ext, "
            + "s.abbre AS alias, s.pan, s.cp_category_code AS cpCategoryCode, s.cp_gstin_no AS cpGstinNo, "
            + "s.companytype AS cpType, s.industrytype AS indType, s.bcp, s.bfx2 AS bmobile, s.bctname AS bcity, "
            + "s.baddr, s.bpin, s.fintradegrp_code AS finTradeGrpCode, s.purtermmain_code AS purTermMainCode, "
            + "s.admcmptax_code AS admCmpTaxCode, s.purchase_glcode AS purchaseGlCode, s.tdssrccode AS tdsSrcCode, "
            + "s.tdscategory AS tdsCategory, s.bdist, s.bemail, s.bwebsite, s.rem, s.product, s.brand, s.slowner, "
            + "s.cinno, s.cp_gstin_state_code AS cpGstinStateCode, s.bankname, s.bankaccountno, s.bankifccode, "
            + "s.bankmicrcode, s.bankrtgscode, s.chqlabel, s.default_markup AS defaultMarkup, "
            + "s.round_off_markup AS roundOffMarkup, s.limit AS limitMultiples, s.default_markup_wsp AS defaultMarkupWsp, "
            + "s.round_off_markup_wsp AS roundOffMarkupWsp, s.limit_wsp AS limitWspMultiples, s.pricetype AS priceType, "
            + "s.purformcode AS purFormCode, s.due_date_basis AS dueDateBasis, s.whether_consignment AS whetherConsignment, "
            + "s.pur_duedays AS purDueDays, s.pur_delivery_buffer_days AS purDeliveryBufferDays, s.po_order_limit AS poOrderLimit, "
            + "s.lgt_appl AS lgtAppl, s.gatein_appl AS gateInAppl, s.saltermcode AS salTermCode, s.crdays AS crDays, s.cramt AS crAmt "
            + "FROM finsl s LEFT JOIN admcls c ON s.clscode = c.clscode WHERE s.slid = :slid")
    FinSl findBySlid(@Bind("slid") String slid);

    /**
     * Returns the count of finsl records with the given slid (used for duplicate
     * and negative checks).
     */
    @SqlQuery("SELECT COUNT(1) FROM finsl WHERE slid = :slid")
    int countBySlid(@Bind("slid") String slid);

    /**
     * Resolves the first active Vendor/Sub-Ledger ID for duplicate scenario tests.
     */
    @SqlQuery("SELECT slid FROM finsl WHERE ext = 'N' AND slid IS NOT NULL AND TRIM(slid) != '' ORDER BY slcode LIMIT 1")
    java.util.Optional<String> findFirstActiveSlid();

    /**
     * Resolves the latest aud2_finsl audit row joined with aud2_transaction for save-time validation (VR-08).
     */
    @SqlQuery("SELECT a.transaction_id, a.action, a.action_subtype, a.slcode, a.slid, t.transaction_date "
            + "FROM aud2_finsl a "
            + "JOIN aud2_transaction t ON a.transaction_id = t.transaction_id "
            + "WHERE a.slcode = :slcode "
            + "ORDER BY a.transaction_id DESC LIMIT 1")
    @RegisterBeanMapper(com.gsl.model.finance.Aud2FinSlRow.class)
    com.gsl.model.finance.Aud2FinSlRow findLatestAuditRow(@Bind("slcode") long slcode);
}
