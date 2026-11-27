package com.gsl.file.factory;

import com.gsl.file.generator.FileContentGenerator;
import com.gsl.file.generator.TxtFileGenerator;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileGenerationContext;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/** Registry-based factory; register a new {@link FileContentGenerator} to add a format. */
public class FileArtifactFactory {

    private static final Path ARTIFACT_ROOT = Path.of("target", "test-artifacts");

    private final Map<FileFormat, FileContentGenerator> generators = new EnumMap<>(FileFormat.class);

    public FileArtifactFactory() {
        register(new TxtFileGenerator());
        register(new com.gsl.file.generator.XlsxFileGenerator());
        register(new com.gsl.file.generator.PdfDocumentGenerator());
        register(new com.gsl.file.generator.ImageDocumentGenerator(FileFormat.PNG));
        register(new com.gsl.file.generator.ImageDocumentGenerator(FileFormat.JPG));
        register(new com.gsl.file.generator.DocxDocumentGenerator());
    }

    public FileArtifactFactory register(FileContentGenerator generator) {
        generators.put(generator.supportedFormat(), generator);
        return this;
    }

    public GeneratedFile generate(FileSpec spec, FileGenerationContext ctx) {
        FileContentGenerator g = generators.get(spec.getFormat());
        if (g == null) {
            throw new IllegalArgumentException("Unsupported file format: " + spec.getFormat());
        }
        return g.generate(spec, ctx);
    }

    /** Convenience: generates into a fresh, invocation-unique directory under target/test-artifacts. */
    public GeneratedFile generate(FileSpec spec) {
        String execId = UUID.randomUUID().toString().substring(0, 8);
        Path dir = ARTIFACT_ROOT.resolve(execId).resolve("t" + Thread.currentThread().getId());
        return generate(spec, FileGenerationContext.builder().executionId(execId).outputDirectory(dir).build());
    }

    /** Best-effort cleanup of the generated file and its now-empty invocation directories. */
    public static void cleanup(GeneratedFile file) {
        try {
            Files.deleteIfExists(file.getPath());
            Path p = file.getPath().getParent();
            for (int i = 0; i < 2 && p != null && Files.isDirectory(p); i++, p = p.getParent()) {
                try (Stream<Path> s = Files.list(p)) {
                    if (s.findAny().isPresent()) {
                        break;
                    }
                }
                Files.deleteIfExists(p);
            }
        } catch (Exception ignored) {
            // cleanup must never fail a test
        }
    }
}
