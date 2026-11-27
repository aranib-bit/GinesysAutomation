package com.gsl.file.generator;

import com.gsl.docsim.model.AttachmentSubject;
import com.gsl.docsim.model.AttachmentType;
import com.gsl.docsim.model.DocumentModel;
import com.gsl.docsim.provider.DocumentModelFactory;
import com.gsl.docsim.renderer.PdfRenderer;
import com.gsl.docsim.template.HtmlTemplateEngine;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.io.FileHashUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates a realistic supporting document as PDF. The document type comes from {@code FileSpec.contentParameters["docType"]} (an
 * {@link AttachmentType}), its content from the {@code subject.*} parameters ({@link AttachmentSubject}); the SHA-256 is taken from the written file.
 */
public class PdfDocumentGenerator implements FileContentGenerator {

    public static final String DOC_TYPE_PARAM = "docType";
    public static final String QR_PARAM = "qr";

    @Override
    public FileFormat supportedFormat() {
        return FileFormat.PDF;
    }

    @Override
    public GeneratedFile generate(FileSpec spec, FileGenerationContext ctx) {
        AttachmentType type = AttachmentType.parse(spec.getContentParameters().getOrDefault(DOC_TYPE_PARAM, AttachmentType.PURCHASE_INVOICE.name()));
        if (!type.hasTemplate()) {
            throw new IllegalArgumentException("No template built yet for document type " + type);
        }
        String name = FileNames.build(spec.getFileNamePrefix(), ctx.getExecutionId(), "pdf");
        Path dir = ctx.getOutputDirectory().normalize();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir)) {
            throw new IllegalArgumentException("Generated file escapes output directory: " + name);
        }
        DocumentModel model = DocumentModelFactory.build(type, AttachmentSubject.fromParameters(spec.getContentParameters()), spec.getRandomSeed());
        boolean qr = !"false".equalsIgnoreCase(spec.getContentParameters().get(QR_PARAM));
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create " + dir, e);
        }
        PdfRenderer.render(HtmlTemplateEngine.render(model, com.gsl.docsim.template.RenderOptions.fromParameters(spec.getContentParameters(), spec.getRandomSeed())), file);
        return GeneratedFile.builder()
                .path(file).fileName(name).format(FileFormat.PDF)
                .sizeInBytes(FileHashUtils.size(file)).sha256(FileHashUtils.sha256(file))
                .contentProfile(type.name()).executionId(ctx.getExecutionId())
                .randomSeed(spec.getRandomSeed()).build();
    }
}
