package com.gsl.infrastructure.storage.integrity;

import java.io.InputStream;

/**
 * Optional extension point for FORMAT_VALIDATION: a parser or decoder for one file type (PDF structure, image decode, XLSX open ...). Kept modular -
 * the first release registers none, and a validator is added only when a test needs it (its dependency and licence are reviewed then).
 */
public interface FileFormatValidator {

    /** True when this validator handles the file (usually by extension). */
    boolean supports(String fileName);

    /** @return null when the bytes parse correctly, otherwise a short, safe reason. */
    String validate(InputStream input, String fileName);
}
