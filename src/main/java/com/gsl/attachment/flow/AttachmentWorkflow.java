package com.gsl.attachment.flow;

import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.validation.AttachmentValidationPlan;
import com.gsl.attachment.validation.AttachmentValidationResult;
import com.gsl.attachment.validation.AttachmentValidationService;
import com.gsl.file.factory.FileArtifactFactory;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.reports.ReportLogger;

/**
 * Orchestrates attachment operations. Document-agnostic: the UI mechanics come from
 * {@link AttachmentUi}, assertions from {@link AttachmentValidationService}.
 * Upload is split from validation because backend checks need the saved document number,
 * which only exists after the document is saved.
 */
public class AttachmentWorkflow {

    private final FileArtifactFactory fileFactory;
    private final AttachmentValidationService validationService;

    public AttachmentWorkflow(FileArtifactFactory fileFactory, AttachmentValidationService validationService) {
        this.fileFactory = fileFactory;
        this.validationService = validationService;
    }

    /** Generates the file for the scenario (no UI). */
    public GeneratedFile generate(FileSpec spec) {
        GeneratedFile file = fileFactory.generate(spec);
        ReportLogger.business("Generated attachment file {} ({} bytes, sha256={}, profile={}, seed={})",
                file.getFileName(), file.getSizeInBytes(), file.getSha256(), file.getContentProfile(),
                file.getRandomSeed());
        return file;
    }

    /** Uploads through the document's attachment UI. Never retried automatically (duplicate risk). */
    public void upload(AttachmentUi ui, GeneratedFile file) {
        ReportLogger.uiAction("Uploading attachment {}", file.getFileName());
        ui.uploadFile(file.getPath());
    }

    public AttachmentValidationResult validate(AttachmentUi ui, AttachmentReference ref, GeneratedFile file,
                                               AttachmentValidationPlan plan) {
        return validationService.validate(ui, ref, file, plan);
    }

    public void delete(AttachmentUi ui, String fileName) {
        ReportLogger.uiAction("Deleting attachment {}", fileName);
        ui.deleteAttachment(fileName);
    }

    public void cleanup(GeneratedFile file) {
        FileArtifactFactory.cleanup(file);
    }
}
