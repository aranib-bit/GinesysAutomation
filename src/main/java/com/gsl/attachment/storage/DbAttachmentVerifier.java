package com.gsl.attachment.storage;

import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.model.AttachmentStorageMode;
import com.gsl.attachment.validation.AttachmentCheck;
import com.gsl.attachment.validation.AttachmentCheckResult;
import com.gsl.database.DatabaseManager;
import com.gsl.database.DbAvailability;
import com.gsl.database.dao.adm.AdmAttachedFilesDao;
import com.gsl.file.model.GeneratedFile;
import com.gsl.model.adm.AdmAttachedFile;
import com.gsl.utils.io.FileHashUtils;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Verifies the attachment row in {@code admattached_files} (read-only):
 * row exists for the document's entry_code with a matching file name, entry_type (when asserted),
 * extension and size; when the bytes are stored inline their SHA-256 is compared too. When
 * {@code filestorage} is empty the bytes live in external (Azure Blob) storage - this verifier
 * reports that explicitly and the Azure verifier (follow-up) covers the byte-level proof.
 */
public class DbAttachmentVerifier implements AttachmentStorageVerifier {

    private final Supplier<AdmAttachedFilesDao> daoSupplier;

    public DbAttachmentVerifier() {
        this(() -> DatabaseManager.getJdbi().onDemand(AdmAttachedFilesDao.class));
    }

    public DbAttachmentVerifier(Supplier<AdmAttachedFilesDao> daoSupplier) {
        this.daoSupplier = daoSupplier;
    }

    @Override
    public AttachmentStorageMode mode() {
        return AttachmentStorageMode.DB_TABLE;
    }

    @Override
    public AttachmentCheckResult verify(AttachmentReference ref, GeneratedFile expected) {
        if (!DbAvailability.isAvailable()) {
            return AttachmentCheckResult.skip(AttachmentCheck.STORAGE, "db.available=no - DB attachment check skipped");
        }
        if (ref.getEntryCode() == null || ref.getEntryCode().isBlank()) {
            return AttachmentCheckResult.error(AttachmentCheck.STORAGE, "Reference has no entryCode to look up");
        }
        AdmAttachedFilesDao dao;
        List<AdmAttachedFile> rows;
        try {
            dao = daoSupplier.get();
            rows = dao.findByEntryCode(ref.getEntryCode());
        } catch (RuntimeException e) {
            return AttachmentCheckResult.error(AttachmentCheck.STORAGE,
                    "DB lookup failed (" + e.getClass().getSimpleName() + "): " + e.getMessage());
        }
        return evaluate(ref, expected, rows, dao);
    }

    /** Pure evaluation of the fetched rows (unit-testable without a database). */
    public AttachmentCheckResult evaluate(AttachmentReference ref, GeneratedFile expected,
                                   List<AdmAttachedFile> rows, AdmAttachedFilesDao dao) {
        String name = ref.getFileName() != null ? ref.getFileName() : expected.getFileName();
        Optional<AdmAttachedFile> match = rows.stream().filter(r -> nameMatches(r.getFilename(), name)).findFirst();
        if (match.isEmpty()) {
            return AttachmentCheckResult.fail(AttachmentCheck.STORAGE, name + " for entry_code=" + ref.getEntryCode(),
                    rows.size() + " row(s), none with that file name", "attachment row not found in admattached_files");
        }
        AdmAttachedFile row = match.get();
        if (ref.getEntryType() != null && !ref.getEntryType().equalsIgnoreCase(row.getEntryType())) {
            return AttachmentCheckResult.fail(AttachmentCheck.STORAGE, ref.getEntryType(), row.getEntryType(),
                    "entry_type mismatch");
        }
        String ext = "." + expected.getFormat().getExtension();
        if (row.getFiletype() != null && !ext.equalsIgnoreCase(row.getFiletype())) {
            return AttachmentCheckResult.fail(AttachmentCheck.STORAGE, ext, row.getFiletype(), "filetype mismatch");
        }
        if (row.getFilesize() != expected.getSizeInBytes()) {
            return AttachmentCheckResult.fail(AttachmentCheck.STORAGE, String.valueOf(expected.getSizeInBytes()),
                    String.valueOf(row.getFilesize()), "filesize mismatch");
        }
        if (row.getFilestorageBytes() > 0) {
            byte[] bytes = dao.findBytesByCode(row.getCode());
            String actualHash = FileHashUtils.sha256(bytes);
            return AttachmentCheckResult.compare(AttachmentCheck.STORAGE, expected.getSha256(), actualHash,
                    "inline filestorage SHA-256");
        }
        return AttachmentCheckResult.pass(AttachmentCheck.STORAGE,
                "row for " + name + " size=" + expected.getSizeInBytes(),
                "code=" + row.getCode() + " entry_type=" + row.getEntryType() + " size=" + row.getFilesize()
                        + " (bytes held in external blob storage; byte-level check pending Azure verifier)");
    }

    /** Stored name is a blob path "TYPE/code/epoch/original"; accept exact or path-suffix match. */
    public static boolean nameMatches(String stored, String original) {
        return stored != null && (stored.equals(original) || stored.endsWith("/" + original));
    }
}
