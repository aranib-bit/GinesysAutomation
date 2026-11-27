package com.gsl.attachment.validation;

import com.gsl.attachment.flow.AttachmentUi;
import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.storage.AttachmentStorageResolver;
import com.gsl.file.model.GeneratedFile;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.io.FileComparator;

import java.nio.file.Path;
import java.util.List;

/**
 * Runs the checks selected by an {@link AttachmentValidationPlan} and reports each stage.
 * UI/METADATA work from the attachment list; DOWNLOAD/INTEGRITY download once and share the file;
 * STORAGE is delegated to the resolver (DB now, Azure later). Infra failures are ERROR, not FAIL.
 */
public class AttachmentValidationService {

    private final AttachmentStorageResolver storageResolver;

    public AttachmentValidationService(AttachmentStorageResolver storageResolver) {
        this.storageResolver = storageResolver;
    }

    public AttachmentValidationResult validate(AttachmentUi ui, AttachmentReference ref,
                                               GeneratedFile expected, AttachmentValidationPlan plan) {
        AttachmentValidationResult out = new AttachmentValidationResult();
        String name = expected.getFileName();

        List<String> names = null;
        if (plan.includes(AttachmentCheck.UI) || plan.includes(AttachmentCheck.METADATA)) {
            names = safeList(ui, out);
        }
        if (plan.includes(AttachmentCheck.UI) && names != null) {
            report(out, names.contains(name)
                    ? AttachmentCheckResult.pass(AttachmentCheck.UI, name + " listed", "listed")
                    : AttachmentCheckResult.fail(AttachmentCheck.UI, name + " listed", names.toString(),
                    "attachment not displayed in list"));
        }
        if (plan.includes(AttachmentCheck.METADATA) && names != null) {
            long count = names.stream().filter(name::equals).count();
            report(out, count == 1
                    ? AttachmentCheckResult.pass(AttachmentCheck.METADATA, "1 row", "1 row")
                    : AttachmentCheckResult.fail(AttachmentCheck.METADATA, "1 row", count + " row(s)",
                    "unexpected number of attachment rows with this name"));
        }

        Path downloaded = null;
        if (plan.includes(AttachmentCheck.DOWNLOAD) || plan.includes(AttachmentCheck.INTEGRITY)) {
            try {
                downloaded = ui.downloadAttachment(name);
                report(out, AttachmentCheckResult.pass(AttachmentCheck.DOWNLOAD, "download completes",
                        "downloaded " + downloaded.getFileName()));
            } catch (RuntimeException e) {
                report(out, AttachmentCheckResult.fail(AttachmentCheck.DOWNLOAD, "download completes", "failed",
                        e.getClass().getSimpleName() + ": " + e.getMessage()));
            }
        }
        if (plan.includes(AttachmentCheck.INTEGRITY)) {
            report(out, downloaded == null
                    ? AttachmentCheckResult.skip(AttachmentCheck.INTEGRITY, "no downloaded file to compare")
                    : integrity(expected, downloaded));
        }
        if (plan.includes(AttachmentCheck.STORAGE)) {
            report(out, storageResolver.verify(ref, expected));
        }
        return out;
    }

    private AttachmentCheckResult integrity(GeneratedFile expected, Path downloaded) {
        // Bytes are compared (size, SHA-256 and the first differing offset), never base64 text.
        FileComparator.Result cmp = FileComparator.compare(expected.getPath(), downloaded);
        if (!cmp.identical()) {
            return AttachmentCheckResult.fail(AttachmentCheck.INTEGRITY, expected.getSizeInBytes() + " bytes, sha256=" + expected.getSha256(),
                    cmp.actualSize() + " bytes, sha256=" + cmp.actualSha256(), "downloaded content differs: " + cmp.describe());
        }
        return AttachmentCheckResult.compare(AttachmentCheck.INTEGRITY, expected.getSha256(),
                cmp.actualSha256(), "downloaded bytes identical (" + cmp.actualSize() + " bytes)");
    }

    private List<String> safeList(AttachmentUi ui, AttachmentValidationResult out) {
        try {
            return ui.listAttachmentNames();
        } catch (RuntimeException e) {
            report(out, AttachmentCheckResult.error(AttachmentCheck.UI,
                    "could not read attachment list: " + e.getClass().getSimpleName() + ": " + e.getMessage()));
            return null;
        }
    }

    private void report(AttachmentValidationResult out, AttachmentCheckResult r) {
        out.add(r);
        String line = "Attachment " + r.getCheck() + ": " + r.getStatus()
                + (r.getStatus() == AttachmentCheckResult.Status.PASS
                ? " (" + r.getActual() + ")"
                : " expected=" + r.getExpected() + " actual=" + r.getActual() + " " + r.getDetail());
        switch (r.getStatus()) {
            case PASS -> ReportLogger.validation(line);
            case SKIP -> ReportLogger.validationWarn(line);
            default -> ReportLogger.validationError(line);
        }
    }
}
