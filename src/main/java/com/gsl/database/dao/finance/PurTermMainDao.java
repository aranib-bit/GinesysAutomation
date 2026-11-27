package com.gsl.database.dao.finance;

import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.Optional;

/**
 * DAO for purtermmain — Purchase Term master.
 */
public interface PurTermMainDao {

    @SqlQuery("SELECT name FROM purtermmain WHERE ext = 'N' ORDER BY code LIMIT 1")
    Optional<String> findFirstActivePurchaseTerm();

    @SqlQuery("SELECT name FROM purtermmain WHERE code = :code")
    Optional<String> findNameByCode(@org.jdbi.v3.sqlobject.customizer.Bind("code") Long code);
}
