package com.gsl.file.model;

import lombok.Getter;

/** Supported generated-file formats. Add a constant plus a generator to extend. */
@Getter
public enum FileFormat {
    TXT("txt"),
    CSV("csv"),
    XLSX("xlsx"),
    /** Document simulation engine outputs (Part A): what ERP users really upload. */
    PDF("pdf"),
    PNG("png"),
    JPG("jpg"),
    DOCX("docx");

    private final String extension;

    FileFormat(String extension) {
        this.extension = extension;
    }
}
