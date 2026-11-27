package com.gsl.file.model;

import lombok.Builder;
import lombok.Value;

import java.nio.file.Path;

/** Per-invocation context: isolates artifacts so parallel tests never share files. */
@Value
@Builder
public class FileGenerationContext {
    /** Unique id for this execution (used in the filename and directory). */
    String executionId;
    /** Directory the file is created in (unique per invocation). */
    Path outputDirectory;
}
