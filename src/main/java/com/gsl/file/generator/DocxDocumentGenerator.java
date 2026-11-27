package com.gsl.file.generator;

import com.gsl.docsim.model.AttachmentSubject;
import com.gsl.docsim.model.AttachmentType;
import com.gsl.docsim.model.DocumentModel;
import com.gsl.docsim.provider.DocumentModelFactory;
import com.gsl.docsim.renderer.DocxRenderer;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.io.FileHashUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** An editable Word document ({@link DocxRenderer}); the type comes from {@code contentParameters["docType"]}, the content from {@code subject.*}. */
public class DocxDocumentGenerator implements FileContentGenerator {

    @Override
    public FileFormat supportedFormat() {
        return FileFormat.DOCX;
    }

    @Override
    public GeneratedFile generate(FileSpec spec, FileGenerationContext ctx) {
        AttachmentType type = AttachmentType.parse(spec.getContentParameters().getOrDefault(PdfDocumentGenerator.DOC_TYPE_PARAM,
                AttachmentType.PURCHASE_INVOICE.name()));
        if (!DocxRenderer.supports(type)) throw new IllegalArgumentException("No DOCX layout for document type " + type);
        String name = FileNames.build(spec.getFileNamePrefix(), ctx.getExecutionId(), "docx");
        Path dir = ctx.getOutputDirectory().normalize();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir)) throw new IllegalArgumentException("Generated file escapes output directory: " + name);
        DocumentModel model = DocumentModelFactory.build(type, AttachmentSubject.fromParameters(spec.getContentParameters()), spec.getRandomSeed());
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create " + dir, e);
        }
        DocxRenderer.render(model, file);
        return GeneratedFile.builder()
                .path(file).fileName(name).format(FileFormat.DOCX)
                .sizeInBytes(FileHashUtils.size(file)).sha256(FileHashUtils.sha256(file))
                .contentProfile(type.name()).executionId(ctx.getExecutionId())
                .randomSeed(spec.getRandomSeed()).build();
    }
}
