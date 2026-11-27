package com.gsl.database.dao.adm;

import com.gsl.model.adm.AdmAttachedFile;
import org.jdbi.v3.sqlobject.config.RegisterBeanMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.statement.SqlQuery;

import java.util.List;

/** Read-only DAO for admattached_files (document attachments metadata). */
@RegisterBeanMapper(AdmAttachedFile.class)
public interface AdmAttachedFilesDao {

    /** Metadata only - never pulls the bytea; octet_length gives the inline byte count. */
    @SqlQuery("SELECT code, entry_type, entry_code, filename, filetype, CAST(filesize AS bigint) AS filesize, "
            + "COALESCE(octet_length(filestorage), 0) AS filestorage_bytes, uploadedby_ecode, uploadedon "
            + "FROM admattached_files WHERE entry_code = :entryCode ORDER BY code DESC")
    List<AdmAttachedFile> findByEntryCode(@Bind("entryCode") String entryCode);

    @SqlQuery("SELECT COUNT(*) FROM admattached_files WHERE entry_code = :entryCode")
    int countByEntryCode(@Bind("entryCode") String entryCode);

    /** Inline bytes for one attachment row (empty when stored externally). */
    @SqlQuery("SELECT filestorage FROM admattached_files WHERE code = :code")
    byte[] findBytesByCode(@Bind("code") long code);
}
