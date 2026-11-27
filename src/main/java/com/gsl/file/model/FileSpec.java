package com.gsl.file.model;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.Map;

/** Describes the file to generate (instructions, never bytes). */
@Value
@Builder(toBuilder = true)
public class FileSpec {
    FileFormat format;
    /** Human-readable filename base; sanitized before use. */
    String fileNamePrefix;
    /** Selects the content template, e.g. BASIC_TEXT, MULTI_LINE_TEXT, UNICODE_TEXT, EMPTY. */
    String contentProfile;
    @Builder.Default int recordCount = 1;
    @Singular("param") Map<String, String> contentParameters;
    /** Seed for generated variable content so a failed run can be reproduced. */
    long randomSeed;
}
