package com.gsl.file.model;

import lombok.Builder;
import lombok.Value;

import java.nio.file.Path;

/** Immutable description of a generated physical file. */
@Value
@Builder
public class GeneratedFile {
    Path path;
    String fileName;
    FileFormat format;
    long sizeInBytes;
    String sha256;
    String contentProfile;
    String executionId;
    long randomSeed;
}
