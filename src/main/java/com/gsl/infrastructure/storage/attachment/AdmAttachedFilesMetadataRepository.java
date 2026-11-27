package com.gsl.infrastructure.storage.attachment;

import com.gsl.database.DatabaseManager;
import com.gsl.database.dao.adm.AdmAttachedFilesDao;
import com.gsl.infrastructure.storage.path.AttachmentStorageCategory;
import com.gsl.model.adm.AdmAttachedFile;

import java.util.List;
import java.util.function.Supplier;

/**
 * {@link AttachmentMetadataRepository} over {@code admattached_files}. Maps only what the table really carries (probed 2026-11-27): the stored
 * {@code filename} is the key INSIDE the tenant folder ({@code <TYPE>/<entry_code>/<epoch seconds>/<name>}); in the container the object lives under
 * {@code <enterprise_id>/<instance_id>/<filename>} (confirmed in Storage Explorer 2026-11-28). Both ids are one row of {@code gateway.packdef}
 * ({@code enterprise_id}, {@code instance_id}) per ERP instance, so they are read from the DB the test runs against, never configured. There is no
 * stored checksum, no namespace and no content type column.
 */
public final class AdmAttachedFilesMetadataRepository implements AttachmentMetadataRepository {

    private final Supplier<AdmAttachedFilesDao> dao;
    private final Supplier<String[]> tenantIds;

    public AdmAttachedFilesMetadataRepository() {
        this(() -> DatabaseManager.getJdbi().onDemand(AdmAttachedFilesDao.class), AdmAttachedFilesMetadataRepository::readTenantIds);
    }

    public AdmAttachedFilesMetadataRepository(Supplier<AdmAttachedFilesDao> dao) {
        this(dao, () -> new String[]{null, null});
    }

    /** @param tenantIds {enterpriseId, instanceId} (either may be null when unknown) */
    public AdmAttachedFilesMetadataRepository(Supplier<AdmAttachedFilesDao> dao, Supplier<String[]> tenantIds) {
        this.dao = dao;
        this.tenantIds = tenantIds;
    }

    @Override
    public List<AttachmentMetadata> findByEntryCode(String entryCode) {
        String[] ids = tenantIds.get();
        return dao.get().findByEntryCode(entryCode).stream().map(AdmAttachedFilesMetadataRepository::map)
                .map(m -> m.toBuilder().enterpriseId(ids[0]).instanceId(ids[1]).build()).toList();
    }

    /** {enterpriseId, instanceId}: environment config, then {@code gateway.packdef}, then the license API (see {@link TenantIds}). */
    private static String[] readTenantIds() {
        return TenantIds.resolve();
    }

    /** Pure mapping (public for unit tests). */
    public static AttachmentMetadata map(AdmAttachedFile row) {
        return map(row.getFilename(), row.getCode(), row.getEntryType(), row.getEntryCode(), row.getFiletype(), row.getFilesize());
    }

    /** Pure mapping from the stored key and the columns / API fields that describe it (an API file's entry type is the key's first segment). */
    public static AttachmentMetadata map(String key, Object code, String entryType, Object entryCode, String fileType, Long fileSize) {
        String[] seg = key == null ? new String[0] : key.split("/");
        String fileName = seg.length == 0 ? key : seg[seg.length - 1];
        String timestamp = seg.length == 4 ? seg[2] : null;       // observed form <TYPE>/<entry_code>/<epoch>/<name>
        return AttachmentMetadata.builder()
                .attachmentId(String.valueOf(code))
                .entryType(entryType != null ? entryType : seg.length > 0 ? seg[0] : null)
                .entryCode(entryCode == null ? null : String.valueOf(entryCode))
                .timestamp(timestamp)
                .fileName(fileName)
                .contentType(fileType)
                .fileSize(fileSize)
                .category(AttachmentStorageCategory.DOCUMENT_FINAL)
                .storedObjectKey(key)
                .build();
    }
}
