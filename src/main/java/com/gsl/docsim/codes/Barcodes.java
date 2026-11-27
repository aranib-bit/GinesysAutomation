package com.gsl.docsim.codes;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;

import java.io.ByteArrayOutputStream;
import java.util.Base64;

/** Code 128 barcodes (ZXing) as PNG bytes or an inline {@code data:} URI. */
public final class Barcodes {

    private Barcodes() {}

    public static byte[] png(String value, int width, int height) {
        try {
            BitMatrix matrix = new Code128Writer().encode(value, BarcodeFormat.CODE_128, width, height);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to encode barcode", e);
        }
    }

    public static String dataUri(String value, int width, int height) {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(png(value, width, height));
    }
}
