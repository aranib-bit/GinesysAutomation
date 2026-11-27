package com.tests.API;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Grep gate test enforcing architectural rule (CODE_STYLE 5.1 & CENTRAL_FIELD_UTILITY_PLAN):
 * Sub-ledger page component layer must drive UI natively without ExtJS JavaScript combo injection
 * or Keys.ENTER guessing.
 */
public class NoExtJsFallbackGrepTest {

    private static final Pattern BANNED_PATTERN = Pattern.compile(
            "Ext\\.ComponentQuery|setExtJsCombo|setGridCellValue|startEdit|WindowManager|Keys\\.ENTER");

    @Test
    public void testNoExtJsComboOrEnterGuessingInSubLedger() throws IOException {
        Path subledgerDir = Paths.get("src", "main", "java", "com", "gsl", "pages", "pagecomponent", "Common", "subledger");
        Assert.assertTrue(Files.exists(subledgerDir), "SubLedger directory must exist: " + subledgerDir.toAbsolutePath());

        List<String> violations = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(subledgerDir)) {
            paths.filter(p -> p.toString().endsWith(".java"))
                 .forEach(path -> {
                     try {
                         List<String> lines = Files.readAllLines(path);
                         for (int i = 0; i < lines.size(); i++) {
                             String line = lines.get(i);
                             // Skip comments if any
                             String trimmed = line.trim();
                             if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) {
                                 continue;
                             }
                             Matcher m = BANNED_PATTERN.matcher(line);
                             if (m.find()) {
                                 violations.add(path.getFileName() + ":" + (i + 1) + " [" + m.group() + "] -> " + trimmed);
                             }
                         }
                     } catch (IOException e) {
                         throw new RuntimeException(e);
                     }
                 });
        }

        Assert.assertTrue(violations.isEmpty(),
                "Found banned ExtJS injection / Keys.ENTER usages in SubLedger page components:\n"
                        + String.join("\n", violations));
    }
}
