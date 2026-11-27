package com.gsl.docsim.assets;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Random;

/** Synthetic brand assets drawn with Java2D (never real company logos or real signatures): an initial-in-a-circle logo and a hand-drawn-looking signature. */
public final class Assets {

    static {
        System.setProperty("java.awt.headless", "true");
    }

    private Assets() {}

    public static String logoDataUri(String companyName, long seed) {
        Random r = new Random(seed ^ 0x106AL);
        int size = 160;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color fill = Color.getHSBColor(r.nextFloat(), 0.55f, 0.55f);
        g.setColor(fill);
        g.fillOval(4, 4, size - 8, size - 8);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(5));
        g.drawOval(14, 14, size - 28, size - 28);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 84));
        String initial = companyName == null || companyName.isBlank() ? "G" : companyName.substring(0, 1).toUpperCase();
        int w = g.getFontMetrics().stringWidth(initial);
        g.drawString(initial, (size - w) / 2, size / 2 + 30);
        g.dispose();
        return png(img);
    }

    public static String signatureDataUri(long seed) {
        Random r = new Random(seed ^ 0x51671L);
        int w = 300, h = 100;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(20, 30, 110));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D path = new Path2D.Double();
        double x = 12, y = 60;
        path.moveTo(x, y);
        for (int i = 0; i < 5; i++) {
            double nx = x + 40 + r.nextInt(25), ny = 20 + r.nextInt(60);
            path.append(new CubicCurve2D.Double(x, y, x + 15, y - 40 - r.nextInt(25), nx - 15, ny + 40 + r.nextInt(25), nx, ny), true);
            x = nx;
            y = ny;
        }
        g.draw(path);
        g.drawLine(12, 88, 12 + 200 + r.nextInt(60), 80 + r.nextInt(8));
        g.dispose();
        return png(img);
    }

    private static String png(BufferedImage img) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("Unable to draw asset", e);
        }
    }
}
