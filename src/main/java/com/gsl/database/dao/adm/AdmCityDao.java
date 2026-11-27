package com.gsl.database.dao.adm;

import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.Optional;

/**
 * DAO for admcity — City master.
 */
public interface AdmCityDao {

    @SqlQuery("SELECT ctname FROM admcity WHERE ext = 'N' ORDER BY code LIMIT 1")
    Optional<String> findFirstActiveCity();
}
