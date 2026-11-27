package com.gsl.database.dao.adm;

import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.Optional;

/**
 * DAO for admcmptax — Company Tax Region master.
 */
public interface AdmCmpTaxDao {

    @SqlQuery("SELECT name FROM admcmptax WHERE ext = 'N' ORDER BY code LIMIT 1")
    Optional<String> findFirstActiveTaxRegion();

    @SqlQuery("SELECT name FROM admcmptax WHERE code = :code")
    Optional<String> findNameByCode(@org.jdbi.v3.sqlobject.customizer.Bind("code") Long code);
}
