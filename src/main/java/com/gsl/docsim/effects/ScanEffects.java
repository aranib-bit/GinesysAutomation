package com.gsl.docsim.effects;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.InputStream;
import java.util.Random;

/** Java2D post-processing that makes a rendered page look like a scanned or photographed copy. Deterministic for a given seed. */
public final class ScanEffects {

    private ScanEffects() {}

    public static BufferedImage apply(BufferedImage page, ScanOptions o, long seed) {
        Random r = new Random(seed ^ 0x5CA9L);
        BufferedImage img = copy(page);
        if (o.watermark()) watermark(img, o.watermarkText());
        if (!o.scan()) return img;
        if (o.texture()) texture(img, r);
        if (o.shadow()) shadow(img, r);
        if (o.maxRotationDegrees() > 0) img = rotate(img, (r.nextDouble() * 2 - 1) * o.maxRotationDegrees());
        if (o.blur() && o.blurRadius() > 0) img = blur(img, o.blurRadius());
        if (o.noise() && o.noiseLevel() > 0) noise(img, r, o.noiseLevel());
        if (o.crop()) img = crop(img, r);
        return img;
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    private static void watermark(BufferedImage img, String text) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.18f));
        g.setColor(new Color(120, 120, 120));
        g.setFont(font().deriveFont(Font.BOLD, img.getWidth() / 7f));
        g.rotate(-Math.PI / 6, img.getWidth() / 2.0, img.getHeight() / 2.0);
        int w = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (img.getWidth() - w) / 2, img.getHeight() / 2);
        g.dispose();
    }

    private static Font font() {
        try (InputStream in = ScanEffects.class.getClassLoader().getResourceAsStream("attachment/fonts/NotoSans-Bold.ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            return new Font(Font.SANS_SERIF, Font.BOLD, 12);
        }
    }

    /** Warm paper tint with fine grain. */
    private static void texture(BufferedImage img, Random r) {
        Graphics2D g = img.createGraphics();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.10f));
        g.setColor(new Color(235, 225, 200));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.05f));
        for (int i = 0; i < img.getWidth() * img.getHeight() / 400; i++) {
            g.setColor(r.nextBoolean() ? Color.DARK_GRAY : Color.WHITE);
            g.fillRect(r.nextInt(img.getWidth()), r.nextInt(img.getHeight()), 2, 2);
        }
        g.dispose();
    }

    /** Darkened band along one randomly chosen edge, like a page curling away from the scanner glass. */
    private static void shadow(BufferedImage img, Random r) {
        Graphics2D g = img.createGraphics();
        int w = img.getWidth(), h = img.getHeight();
        int band = Math.max(8, w / 18);
        Color dark = new Color(0, 0, 0, 70), clear = new Color(0, 0, 0, 0);
        switch (r.nextInt(4)) {
            case 0 -> { g.setPaint(new GradientPaint(0, 0, dark, band, 0, clear)); g.fillRect(0, 0, band, h); }
            case 1 -> { g.setPaint(new GradientPaint(w, 0, dark, w - band, 0, clear)); g.fillRect(w - band, 0, band, h); }
            case 2 -> { g.setPaint(new GradientPaint(0, 0, dark, 0, band, clear)); g.fillRect(0, 0, w, band); }
            default -> { g.setPaint(new GradientPaint(0, h, dark, 0, h - band, clear)); g.fillRect(0, h - band, w, band); }
        }
        g.dispose();
    }

    private static BufferedImage rotate(BufferedImage img, double degrees) {
        BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(244, 241, 234));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(img, AffineTransform.getRotateInstance(Math.toRadians(degrees), img.getWidth() / 2.0, img.getHeight() / 2.0), null);
        g.dispose();
        return out;
    }

    private static BufferedImage blur(BufferedImage img, int radius) {
        int size = radius * 2 + 1;
        float[] data = new float[size * size];
        java.util.Arrays.fill(data, 1f / data.length);
        return new ConvolveOp(new Kernel(size, size, data), ConvolveOp.EDGE_NO_OP, null).filter(img, null);
    }

    private static void noise(BufferedImage img, Random r, double level) {
        int amp = (int) Math.round(255 * level);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int d = r.nextInt(amp * 2 + 1) - amp;
                int rgb = img.getRGB(x, y);
                int rr = clamp(((rgb >> 16) & 0xFF) + d), gg = clamp(((rgb >> 8) & 0xFF) + d), bb = clamp((rgb & 0xFF) + d);
                img.setRGB(x, y, (rr << 16) | (gg << 8) | bb);
            }
        }
    }

    /** Trims up to ~2% off each edge, as a hand-scanned page is never framed exactly. */
    private static BufferedImage crop(BufferedImage img, Random r) {
        int w = img.getWidth(), h = img.getHeight();
        int l = r.nextInt(Math.max(1, w / 50)), t = r.nextInt(Math.max(1, h / 50));
        int rt = r.nextInt(Math.max(1, w / 50)), b = r.nextInt(Math.max(1, h / 50));
        return img.getSubimage(l, t, w - l - rt, h - t - b);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
