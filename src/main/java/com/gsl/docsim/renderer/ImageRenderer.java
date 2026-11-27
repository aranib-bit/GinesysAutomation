package com.gsl.docsim.renderer;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Rasterises page 1 of a rendered PDF (pure Java, headless) and writes PNG or JPEG. */
public final class ImageRenderer {

    static {
        System.setProperty("java.awt.headless", "true");
    }

    private ImageRenderer() {}

    public static BufferedImage firstPage(byte[] pdf, int dpi) {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFRenderer(doc).renderImageWithDPI(0, dpi, ImageType.RGB);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to rasterise PDF", e);
        }
    }

    public static void writePng(BufferedImage img, Path target) {
        try {
            if (!ImageIO.write(img, "png", target.toFile())) throw new IllegalStateException("No PNG writer");
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write " + target, e);
        }
    }

    public static void writeJpeg(BufferedImage img, Path target, double quality) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(Files.newOutputStream(target))) {
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality((float) Math.max(0.1, Math.min(1.0, quality)));
            writer.setOutput(out);
            writer.write(null, new IIOImage(img, null, null), p);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write " + target, e);
        } finally {
            writer.dispose();
        }
    }
}
