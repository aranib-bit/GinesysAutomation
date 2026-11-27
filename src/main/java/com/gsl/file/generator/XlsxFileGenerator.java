package com.gsl.file.generator;

import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.io.FileHashUtils;
import com.gsl.utils.io.XlsxWriter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates a deterministic single-sheet workbook (wraps {@link XlsxWriter}). One of the types the
 * Ginesys upload dialog allows (xls/xlsx), unlike TXT/CSV. Same spec + executionId + seed always
 * yields the same cell values (the zip container itself is not guaranteed byte-identical, so the
 * SHA-256 is taken from the written file, not predicted).
 */
public class XlsxFileGenerator implements FileContentGenerator {

    @Override
    public FileFormat supportedFormat() {
        return FileFormat.XLSX;
    }

    @Override
    public GeneratedFile generate(FileSpec spec, FileGenerationContext ctx) {
        String profile = spec.getContentProfile() == null ? "BASIC_TEXT" : spec.getContentProfile();
        String name = FileNames.build(spec.getFileNamePrefix(), ctx.getExecutionId(), "xlsx");
        Path dir = ctx.getOutputDirectory().normalize();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir)) {
            throw new IllegalArgumentException("Generated file escapes output directory: " + name);
        }
        int rowCount = "EMPTY".equals(profile) ? 0 : Math.max(1, spec.getRecordCount());
        Random rnd = new Random(spec.getRandomSeed());
        List<String[]> rows = new ArrayList<>();
        for (int i = 1; i <= rowCount; i++) {
            rows.add(new String[]{String.valueOf(i), ctx.getExecutionId(), Integer.toHexString(rnd.nextInt())});
        }
        try {
            java.nio.file.Files.createDirectories(dir);
            XlsxWriter.write(file, "Attachment", new String[]{"Line", "Execution", "Token"}, rows);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write generated file " + name, e);
        }
        return GeneratedFile.builder()
                .path(file).fileName(name).format(FileFormat.XLSX)
                .sizeInBytes(FileHashUtils.size(file)).sha256(FileHashUtils.sha256(file))
                .contentProfile(profile).executionId(ctx.getExecutionId())
                .randomSeed(spec.getRandomSeed()).build();
    }
}
