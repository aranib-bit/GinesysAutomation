package com.gsl.model.adm;

import lombok.Data;

import java.sql.Timestamp;

/**
 * Row of {@code admattached_files} (schema confirmed on clone-idealdb 2026-11-27).
 * <ul>
 *   <li>{@code entryType} - document type key (GRC, SALORD, ...).</li>
 *   <li>{@code entryCode} - owning document's header code (for vouchers: finvchmain.vchcode).</li>
 *   <li>{@code filename} - blob-path style "&lt;TYPE&gt;/&lt;entryCode&gt;/&lt;epoch&gt;/&lt;original name&gt;".</li>
 *   <li>{@code filestorageBytes} - length of the inline {@code filestorage} bytea; 0 when the bytes
 *       live in external (Azure Blob) storage.</li>
 * </ul>
 */
@Data
public class AdmAttachedFile {
    private long code;
    private String entryType;
    private String entryCode;
    private String filename;
    private String filetype;
    private long filesize;
    private long filestorageBytes;
    private Long uploadedbyEcode;
    private Timestamp uploadedon;
}
