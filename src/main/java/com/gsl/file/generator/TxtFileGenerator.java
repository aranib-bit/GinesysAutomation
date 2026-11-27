package com.gsl.file.generator;

import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.io.FileHashUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Generates deterministic UTF-8 text. Profiles: BASIC_TEXT (default, one line), MULTI_LINE_TEXT,
 * UNICODE_TEXT, EMPTY. Same spec + executionId + seed always yields identical bytes.
 */
public class TxtFileGenerator implements FileContentGenerator {

    @Override
    public FileFormat supportedFormat() {
        return FileFormat.TXT;
    }

    @Override
    public GeneratedFile generate(FileSpec spec, FileGenerationContext ctx) {
        String profile = spec.getContentProfile() == null ? "BASIC_TEXT" : spec.getContentProfile();
        String name = FileNames.build(spec.getFileNamePrefix(), ctx.getExecutionId(), "txt");
        Path dir = ctx.getOutputDirectory().normalize();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir)) {
            throw new IllegalArgumentException("Generated file escapes output directory: " + name);
        }
        try {
            Files.createDirectories(dir);
            Files.writeString(file, content(spec, profile, ctx), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write generated file " + name, e);
        }
        return GeneratedFile.builder()
                .path(file).fileName(name).format(FileFormat.TXT)
                .sizeInBytes(FileHashUtils.size(file)).sha256(FileHashUtils.sha256(file))
                .contentProfile(profile).executionId(ctx.getExecutionId())
                .randomSeed(spec.getRandomSeed()).build();
    }

    private String content(FileSpec spec, String profile, FileGenerationContext ctx) {
        if ("EMPTY".equals(profile)) {
            return "";
        }
        int lines = "BASIC_TEXT".equals(profile) ? 1 : Math.max(1, spec.getRecordCount());
        Random rnd = new Random(spec.getRandomSeed());
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= lines; i++) {
            sb.append("Attachment test file | execution=").append(ctx.getExecutionId())
              .append(" | line=").append(i)
              .append(" | token=").append(Integer.toHexString(rnd.nextInt()));
            if ("UNICODE_TEXT".equals(profile)) {
                sb.append(" | कार्य éü ₹ 中文");
            }
            sb.append('\n');
        }
        spec.getContentParameters().forEach((k, v) -> sb.append(k).append('=').append(v).append('\n'));
        return sb.toString();
    }
}
