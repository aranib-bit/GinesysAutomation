package com.gsl.file.generator;

import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;

/** Strategy: one implementation per {@link FileFormat}. */
public interface FileContentGenerator {
    FileFormat supportedFormat();

    GeneratedFile generate(FileSpec spec, FileGenerationContext context);
}
