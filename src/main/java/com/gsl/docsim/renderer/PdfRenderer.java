package com.gsl.docsim.renderer;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** XHTML to PDF with OpenHTMLtoPDF. Pure Java; fonts come from the bundled Noto Sans (so the rupee sign renders on every OS). */
public final class PdfRenderer {

    private PdfRenderer() {}

    public static void render(String xhtml, Path target) {
        try (OutputStream out = Files.newOutputStream(target)) {
            PdfRendererBuilder b = new PdfRendererBuilder();
            b.useFastMode();
            b.useFont(() -> stream("attachment/fonts/NotoSans-Regular.ttf"), "Noto Sans", 400,
                    PdfRendererBuilder.FontStyle.NORMAL, true);
            b.useFont(() -> stream("attachment/fonts/NotoSans-Bold.ttf"), "Noto Sans", 700,
                    PdfRendererBuilder.FontStyle.NORMAL, true);
            b.withHtmlContent(xhtml, null);
            b.toStream(out);
            b.run();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to render PDF " + target, e);
        } catch (Exception e) {
            throw new IllegalStateException("PDF rendering failed for " + target + ": " + e.getMessage(), e);
        }
    }

    public static byte[] renderToBytes(String xhtml) {
        try {
            Files.createDirectories(Path.of("target"));
            Path tmp = Files.createTempFile(Path.of("target"), "docsim-", ".pdf");
            try {
                render(xhtml, tmp);
                return Files.readAllBytes(tmp);
            } finally {
                Files.deleteIfExists(tmp);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to render PDF", e);
        }
    }

    private static InputStream stream(String resource) {
        InputStream in = PdfRenderer.class.getClassLoader().getResourceAsStream(resource);
        if (in == null) throw new IllegalStateException("Bundled font missing: " + resource);
        return in;
    }
}
