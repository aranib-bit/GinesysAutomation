package com.gsl.database.dao.adm;

import com.gsl.model.finance.AdmCls;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.Optional;

/**
 * DAO for admcls — Sub-Ledger Classification master.
 */
@RegisterBeanMapper(AdmCls.class)
public interface AdmClsDao {

    @SqlQuery("SELECT clscode, cmpcode, clsname, clstype, ext FROM admcls WHERE clstype = :clsType AND ext = 'N' ORDER BY clscode LIMIT 1")
    Optional<AdmCls> findFirstActiveByClsType(@Bind("clsType") String clsType);

    @SqlQuery("SELECT clsname FROM admcls WHERE clstype = :clsType AND ext = 'N' ORDER BY clscode LIMIT 1")
    Optional<String> findFirstActiveClsNameByClsType(@Bind("clsType") String clsType);

    @SqlQuery("SELECT clsname FROM admcls WHERE clscode = :clsCode")
    Optional<String> findClsNameByCode(@Bind("clsCode") Long clsCode);
}
