package com.gsl.docsim.effects;

import java.util.Map;

/**
 * Which "scanned copy" effects to apply and how strongly. Carried through {@code FileSpec.contentParameters} (keys {@code scan.*},
 * {@code watermark.*}) so the file framework stays format-agnostic; every value has a default.
 */
public record ScanOptions(boolean scan, double maxRotationDegrees, boolean blur, int blurRadius, boolean noise, double noiseLevel,
                          boolean shadow, boolean crop, boolean texture, double jpegQuality, boolean watermark, String watermarkText) {

    public static ScanOptions fromParameters(Map<String, String> p) {
        return new ScanOptions(bool(p, "scan.enabled", true), dbl(p, "scan.rotation.max.degrees", 2.0), bool(p, "scan.blur.enabled", true),
                (int) dbl(p, "scan.blur.radius", 1), bool(p, "scan.noise.enabled", true), dbl(p, "scan.noise.level", 0.03),
                bool(p, "scan.shadow.enabled", true), bool(p, "scan.crop.enabled", true), bool(p, "scan.texture.enabled", true),
                dbl(p, "scan.jpeg.quality", 0.82), bool(p, "watermark.enabled", false), p.getOrDefault("watermark.text", "COPY"));
    }

    private static boolean bool(Map<String, String> p, String key, boolean def) {
        String v = p.get(key);
        return v == null || v.isBlank() ? def : Boolean.parseBoolean(v.trim());
    }

    private static double dbl(Map<String, String> p, String key, double def) {
        String v = p.get(key);
        return v == null || v.isBlank() ? def : Double.parseDouble(v.trim());
    }
}
