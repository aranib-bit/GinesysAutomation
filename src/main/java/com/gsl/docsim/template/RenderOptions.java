package com.gsl.docsim.template;

import java.util.Map;
import java.util.Set;

/** Page-level switches for HTML rendering, read from {@code FileSpec.contentParameters} ({@code qr}, {@code barcode}, {@code logo}, {@code signature}, {@code page.size}). */
public record RenderOptions(boolean qr, boolean barcode, boolean logo, boolean signature, String pageSize, long seed) {

    private static final Set<String> PAGE_SIZES = Set.of("A4", "A5", "LETTER");

    public static RenderOptions fromParameters(Map<String, String> p, long seed) {
        String size = p.getOrDefault("page.size", "A4").trim().toUpperCase();
        if (!PAGE_SIZES.contains(size)) throw new IllegalArgumentException("attachment.page.size must be one of " + PAGE_SIZES + " but was " + size);
        return new RenderOptions(!"false".equalsIgnoreCase(p.get("qr")), "true".equalsIgnoreCase(p.get("barcode")),
                !"false".equalsIgnoreCase(p.get("logo")), !"false".equalsIgnoreCase(p.get("signature")), size, seed);
    }
}
