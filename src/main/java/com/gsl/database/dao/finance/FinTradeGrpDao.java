package com.gsl.database.dao.finance;

import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.Optional;

/**
 * DAO for fintradegrp — Finance Trade Group master.
 */
public interface FinTradeGrpDao {

    @SqlQuery("SELECT name FROM fintradegrp WHERE ext = 'N' ORDER BY code LIMIT 1")
    Optional<String> findFirstActiveTradeGroup();

    @SqlQuery("SELECT name FROM fintradegrp WHERE code = :code")
    Optional<String> findNameByCode(@org.jdbi.v3.sqlobject.customizer.Bind("code") Long code);
}
