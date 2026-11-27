package com.gsl.file.generator;

import com.gsl.docsim.effects.ScanEffects;
import com.gsl.docsim.effects.ScanOptions;
import com.gsl.docsim.model.AttachmentSubject;
import com.gsl.docsim.model.AttachmentType;
import com.gsl.docsim.model.DocumentModel;
import com.gsl.docsim.provider.DocumentModelFactory;
import com.gsl.docsim.renderer.ImageRenderer;
import com.gsl.docsim.renderer.PdfRenderer;
import com.gsl.docsim.template.HtmlTemplateEngine;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.io.FileHashUtils;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * A realistic supporting document as a PNG or JPEG image: the same model and templates as {@link PdfDocumentGenerator}, rasterised (pure Java) and,
 * unless switched off, made to look scanned ({@link ScanEffects}). One instance per {@link FileFormat} (PNG, JPG).
 */
public class ImageDocumentGenerator implements FileContentGenerator {

    public static final String DPI_PARAM = "render.dpi";
    public static final String BARCODE_PARAM = "barcode";

    private final FileFormat format;

    public ImageDocumentGenerator(FileFormat format) {
        if (format != FileFormat.PNG && format != FileFormat.JPG) throw new IllegalArgumentException("Not an image format: " + format);
        this.format = format;
    }

    @Override
    public FileFormat supportedFormat() {
        return format;
    }

    @Override
    public GeneratedFile generate(FileSpec spec, FileGenerationContext ctx) {
        Map<String, String> p = spec.getContentParameters();
        AttachmentType type = AttachmentType.parse(p.getOrDefault(PdfDocumentGenerator.DOC_TYPE_PARAM, AttachmentType.PURCHASE_INVOICE.name()));
        if (!type.hasTemplate()) throw new IllegalArgumentException("No template built yet for document type " + type);
        String name = FileNames.build(spec.getFileNamePrefix(), ctx.getExecutionId(), format.getExtension());
        Path dir = ctx.getOutputDirectory().normalize();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir)) throw new IllegalArgumentException("Generated file escapes output directory: " + name);

        DocumentModel model = DocumentModelFactory.build(type, AttachmentSubject.fromParameters(p), spec.getRandomSeed());
        boolean qr = !"false".equalsIgnoreCase(p.get(PdfDocumentGenerator.QR_PARAM));
        boolean barcode = "true".equalsIgnoreCase(p.get(BARCODE_PARAM));
        int dpi = Integer.parseInt(p.getOrDefault(DPI_PARAM, "150").trim());
        ScanOptions options = ScanOptions.fromParameters(p);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create " + dir, e);
        }
        byte[] pdf = PdfRenderer.renderToBytes(HtmlTemplateEngine.render(model, com.gsl.docsim.template.RenderOptions.fromParameters(p, spec.getRandomSeed())));
        BufferedImage image = ScanEffects.apply(ImageRenderer.firstPage(pdf, dpi), options, spec.getRandomSeed());
        if (format == FileFormat.PNG) ImageRenderer.writePng(image, file);
        else ImageRenderer.writeJpeg(image, file, options.jpegQuality());
        return GeneratedFile.builder()
                .path(file).fileName(name).format(format)
                .sizeInBytes(FileHashUtils.size(file)).sha256(FileHashUtils.sha256(file))
                .contentProfile(type.name()).executionId(ctx.getExecutionId())
                .randomSeed(spec.getRandomSeed()).build();
    }
}
