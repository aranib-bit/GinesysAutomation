package com.gsl.flow.Finance.Operations.Common;

import com.gsl.attachment.flow.AttachmentWorkflow;
import com.gsl.attachment.storage.DbAttachmentVerifier;
import com.gsl.database.DatabaseManager;
import com.gsl.database.DbAvailability;
import com.gsl.database.dao.adm.AdmAttachedFilesDao;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.model.adm.AdmAttachedFile;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.VoucherAttachmentPanel;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.io.FileComparator;
import com.gsl.utils.io.FileHashUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Multi-file attachment scenarios for the tagged AP/AR/GV tests ({@code attachment.scenario=MULTI}): several files in one voucher, remove
 * before/after saving, and a file uploaded again under the SAME name with DIFFERENT content (the application allows it: two rows, each with its
 * own content). Each
 * scenario ends with {@link Run#expected} (what must be stored) and {@link Run#removed} (what must be gone), which
 * {@link #verifyStoredRows} checks against {@code admattached_files} after Save.
 *
 * <p>Create window: add A, B, C; remove B; upload D under A's name; the two rows named A must each download their own content, and C is
 * compared byte for byte. Edit window: add A; remove it; re-add A's name with new content (the removed content must not come back); then remove one
 * pre-existing attachment when the voucher has any (the others must stay).
 */
final class VoucherAttachmentScenarios {

    private VoucherAttachmentScenarios() {}

    static void run(AttachmentWorkflow wf, VoucherAttachmentPanel panel, VoucherAttachmentFlowSteps.Run run,
                    FileSpec.FileSpecBuilder spec, long seed, String prefix) {
        if (panel.isEditWindow()) {
            editReplace(wf, panel, run, spec, seed, prefix);
        } else {
            multiCreate(wf, panel, run, spec, seed, prefix);
        }
    }

    // ---------------------------------------------------------------- create window

    private static void multiCreate(AttachmentWorkflow wf, VoucherAttachmentPanel panel, VoucherAttachmentFlowSteps.Run run,
                                    FileSpec.FileSpecBuilder spec, long seed, String prefix) {
        ReportLogger.business("Attachment scenario MULTI (create): add 3 files, remove one, upload one name twice with different content");
        GeneratedFile a = run.file;
        GeneratedFile b = gen(wf, run, spec, prefix + "_B", seed + 1);
        GeneratedFile c = gen(wf, run, spec, prefix + "_C", seed + 2);
        wf.upload(panel, a);
        wf.upload(panel, b);
        wf.upload(panel, c);
        assertNames(panel, "after adding 3 files", a.getFileName(), b.getFileName(), c.getFileName());

        wf.delete(panel, b.getFileName());
        assertNames(panel, "after removing " + b.getFileName() + " before saving", a.getFileName(), c.getFileName());
        run.removed.add(b.getFileName());

        // The application allows the same name more than once: the second upload is an additional row, and each row keeps its OWN content.
        GeneratedFile d = sameNameDifferentContent(wf, run, spec, a, seed + 3);
        int rows = panel.uploadSameNameAgain(d.getPath());
        ReportLogger.business("Attachment re-upload under the name {}: {} row(s) with that name now", a.getFileName(), rows);
        assertNames(panel, "after uploading " + a.getFileName() + " a second time with different content (allowed: two rows)",
                a.getFileName(), a.getFileName(), c.getFileName());

        // Record what must be stored BEFORE the content checks, so the after-Save row check still runs (and shows what was really stored)
        // even when a check below fails.
        run.file = c;   // the single-file checks that follow (one row, download, storage) need a name that is unique in the voucher
        run.expected.add(a);
        run.expected.add(d);
        run.expected.add(c);
        assertSeparateContents(panel, a.getFileName(), a, d);
        assertDownload(panel, c.getFileName(), c, "untouched file");
    }

    // ---------------------------------------------------------------- edit window

    private static void editReplace(AttachmentWorkflow wf, VoucherAttachmentPanel panel, VoucherAttachmentFlowSteps.Run run,
                                    FileSpec.FileSpecBuilder spec, long seed, String prefix) {
        List<String> pre = new ArrayList<>(panel.listAttachmentNames());
        ReportLogger.business("Attachment scenario MULTI (edit): voucher already has {} attachment(s) {}", pre.size(), pre);
        GeneratedFile a = run.file;
        wf.upload(panel, a);
        assertNames(panel, "after adding " + a.getFileName(), concat(pre, a.getFileName()));

        wf.delete(panel, a.getFileName());
        assertNames(panel, "after removing the new file again", pre.toArray(new String[0]));

        GeneratedFile a2 = sameNameDifferentContent(wf, run, spec, a, seed + 1);
        wf.upload(panel, a2);
        assertNames(panel, "after re-adding the removed name with new content", concat(pre, a.getFileName()));
        assertDownload(panel, a.getFileName(), a2, "new content under the removed file's name (the removed content must not come back)");
        run.file = a2;
        run.expected.add(a2);

        if (!pre.isEmpty()) {
            String old = pre.get(0);
            wf.delete(panel, old);
            List<String> rest = new ArrayList<>(pre.subList(1, pre.size()));
            assertNames(panel, "after removing the existing attachment " + old, concat(rest, a.getFileName()));
            run.removed.add(old);
            run.kept.addAll(rest);
        } else {
            ReportLogger.validationWarn("Attachment edit scenario: the voucher had no earlier attachment, so removing an existing one was not exercised");
        }
    }

    // ---------------------------------------------------------------- helpers

    private static GeneratedFile gen(AttachmentWorkflow wf, VoucherAttachmentFlowSteps.Run run, FileSpec.FileSpecBuilder spec,
                                     String prefix, long seed) {
        GeneratedFile f = wf.generate(spec.fileNamePrefix(prefix).randomSeed(seed).build());
        run.generated.add(f);
        return f;
    }

    /** A new file carrying {@code original}'s file NAME with different CONTENT (built from another seed, copied into its own folder). */
    private static GeneratedFile sameNameDifferentContent(AttachmentWorkflow wf, VoucherAttachmentFlowSteps.Run run,
                                                          FileSpec.FileSpecBuilder spec, GeneratedFile original, long seed) {
        GeneratedFile other = gen(wf, run, spec, original.getFileName().replaceFirst("\\.[^.]*$", "") + "_alt", seed);
        try {
            Path dir = Files.createDirectories(other.getPath().getParent().resolve("same-name"));
            Path target = dir.resolve(original.getFileName());
            Files.copy(other.getPath(), target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            GeneratedFile renamed = GeneratedFile.builder().path(target).fileName(original.getFileName()).format(other.getFormat())
                    .sizeInBytes(Files.size(target)).sha256(FileHashUtils.sha256(target)).contentProfile(other.getContentProfile())
                    .executionId(other.getExecutionId()).randomSeed(seed).build();
            if (renamed.getSha256().equals(original.getSha256())) {
                throw new IllegalStateException("Test data defect: the 'different content' file is identical to the original ("
                        + original.getSha256() + "); the same-name scenario would prove nothing");
            }
            run.generated.add(renamed);
            return renamed;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to prepare the same-name file " + original.getFileName(), e);
        }
    }

    private static String[] concat(List<String> names, String extra) {
        List<String> all = new ArrayList<>(names);
        all.add(extra);
        return all.toArray(new String[0]);
    }

    /** The panel lists exactly these names (each once, any order). */
    private static void assertNames(VoucherAttachmentPanel panel, String when, String... expected) {
        List<String> actual = new ArrayList<>(panel.listAttachmentNames());
        List<String> want = new ArrayList<>(List.of(expected));
        Collections.sort(actual);
        Collections.sort(want);
        if (!actual.equals(want)) {
            throw new AssertionError("Attachment list " + when + ": expected " + want + " but the panel shows " + actual);
        }
        ReportLogger.validation("Attachment list " + when + ": " + want);
    }

    /** Two rows share a name: downloading each must give one of the two uploaded contents, and the two downloads must differ (no mix-up). */
    private static void assertSeparateContents(VoucherAttachmentPanel panel, String name, GeneratedFile first, GeneratedFile second) {
        int matchedFirst = 0;
        int matchedSecond = 0;
        StringBuilder detail = new StringBuilder();
        for (int row = 0; row < 2; row++) {
            Path downloaded;
            try {
                downloaded = panel.downloadAttachment(name, row);
            } catch (RuntimeException e) {
                detail.append("row ").append(row).append(" download FAILED (").append(e.getMessage()).append("); ");
                continue;   // look at the other row too, so the report shows exactly which one the application cannot serve
            }
            boolean isFirst = FileComparator.compare(first.getPath(), downloaded).identical();
            boolean isSecond = FileComparator.compare(second.getPath(), downloaded).identical();
            detail.append("row ").append(row).append(isFirst ? " = first upload" : isSecond ? " = second upload" : " = NEITHER upload").append("; ");
            if (isFirst) matchedFirst++;
            if (isSecond) matchedSecond++;
        }
        if (matchedFirst != 1 || matchedSecond != 1) {
            throw new AssertionError("Two attachments named " + name + " must keep separate contents, but " + detail);
        }
        ReportLogger.validation("Attachment " + name + " uploaded twice with different content keeps both contents separate: " + detail);
    }

    private static void assertDownload(VoucherAttachmentPanel panel, String name, GeneratedFile expected, String what) {
        Path downloaded = panel.downloadAttachment(name);
        FileComparator.Result r = FileComparator.compare(expected.getPath(), downloaded);
        if (!r.identical()) {
            throw new AssertionError("Attachment download of " + name + " (" + what + ") differs: " + r.describe());
        }
        ReportLogger.validation("Attachment download of " + name + " (" + what + "): " + r.describe());
    }

    // ---------------------------------------------------------------- after Save (database rows)

    /**
     * After Save: downloads every stored row of each uploaded name through the application's own DownloadFile call and checks the bytes. Several
     * rows may share a name; each stored row must hold exactly one upload's content and every upload must be found once (so a first upload that
     * was overwritten by a later one with the same name is reported, with the row's code and key). Scenarios 3, 5 and 15.
     * The expected set is the scenario's files, or the single uploaded file when no scenario ran.
     */
    static void verifySavedContents(VoucherAttachmentFlowSteps.Run run, String entryCode) {
        List<GeneratedFile> expected = run.expected.isEmpty() ? List.of(run.file) : run.expected;
        if (!DbAvailability.isAvailable()) {
            ReportLogger.validationWarn("Attachment download after Save skipped: db.available=no (the stored row codes come from the database)");
            return;
        }
        List<AdmAttachedFile> rows = DatabaseManager.getJdbi().onDemand(AdmAttachedFilesDao.class).findByEntryCode(entryCode);
        Map<String, List<GeneratedFile>> byName = new LinkedHashMap<>();
        for (GeneratedFile e : expected) byName.computeIfAbsent(e.getFileName(), k -> new ArrayList<>()).add(e);
        List<String> problems = new ArrayList<>();
        byName.forEach((name, uploads) -> {
            List<AdmAttachedFile> mine = rows.stream().filter(r -> DbAttachmentVerifier.nameMatches(r.getFilename(), name))
                    .sorted(java.util.Comparator.comparingLong(AdmAttachedFile::getCode)).toList();
            List<String> storedSha = new ArrayList<>();
            StringBuilder rowsDesc = new StringBuilder();
            for (AdmAttachedFile r : mine) {
                try {
                    byte[] bytes = com.gsl.infrastructure.storage.attachment.AttachmentDownloadApi.download(r.getFilename(), r.getCode());
                    storedSha.add(FileHashUtils.sha256(bytes));
                    rowsDesc.append("code ").append(r.getCode()).append(" (").append(bytes.length).append(" bytes, DB size ").append(r.getFilesize()).append("); ");
                } catch (RuntimeException e) {
                    storedSha.add("DOWNLOAD-FAILED");
                    rowsDesc.append("code ").append(r.getCode()).append(" download FAILED (").append(e.getMessage()).append("); ");
                }
            }
            com.gsl.utils.io.ContentMatcher.Match m = com.gsl.utils.io.ContentMatcher.match(storedSha,
                    uploads.stream().map(GeneratedFile::getSha256).toList());
            if (m.ok()) {
                ReportLogger.validation("Attachment " + name + " after Save: every stored row serves its own upload's bytes - " + m.detail() + " [" + rowsDesc.toString().trim() + "]");
            } else {
                problems.add(name + ": " + m.detail() + " [rows: " + rowsDesc.toString().trim() + "]");
            }
        });
        if (!problems.isEmpty()) {
            throw new AssertionError("Attachment content after Save (entry_code=" + entryCode + ") does not match the uploads: " + problems);
        }
    }

    /** Rows of the saved voucher: every expected file stored once with its size, every removed one gone, the untouched ones still there. */
    static void verifyStoredRows(VoucherAttachmentFlowSteps.Run run, String entryCode) {
        if (run.expected.isEmpty() && run.removed.isEmpty()) return;
        if (!DbAvailability.isAvailable()) {
            ReportLogger.validationWarn("Attachment multi-file row check skipped: db.available=no");
            return;
        }
        List<AdmAttachedFile> rows = DatabaseManager.getJdbi().onDemand(AdmAttachedFilesDao.class).findByEntryCode(entryCode);
        Map<String, String> problems = new LinkedHashMap<>();
        Map<String, List<GeneratedFile>> byName = new LinkedHashMap<>();
        for (GeneratedFile e : run.expected) byName.computeIfAbsent(e.getFileName(), k -> new ArrayList<>()).add(e);
        byName.forEach((name, files) -> {
            List<Long> stored = rows.stream().filter(r -> DbAttachmentVerifier.nameMatches(r.getFilename(), name))
                    .map(r -> (long) r.getFilesize()).sorted().toList();
            List<Long> want = files.stream().map(GeneratedFile::getSizeInBytes).sorted().toList();
            if (!stored.equals(want)) {
                problems.put(name, "stored sizes " + stored + " but the uploads were " + want + " bytes");
            }
        });
        for (String gone : run.removed) {
            boolean stillThere = rows.stream().anyMatch(r -> DbAttachmentVerifier.nameMatches(r.getFilename(), gone));
            boolean reAdded = run.expected.stream().anyMatch(e -> e.getFileName().equals(gone));
            if (stillThere && !reAdded) problems.put(gone, "removed in the window but still stored");
        }
        for (String kept : run.kept) {
            if (rows.stream().noneMatch(r -> DbAttachmentVerifier.nameMatches(r.getFilename(), kept))) {
                problems.put(kept, "existing attachment disappeared although it was not removed");
            }
        }
        if (!problems.isEmpty()) {
            throw new AssertionError("Attachment rows of entry_code=" + entryCode + " after Save: " + problems + " (rows: "
                    + rows.stream().map(AdmAttachedFile::getFilename).toList() + ")");
        }
        ReportLogger.db("Attachment rows of entry_code={} after Save match the scenario: stored {}, removed {}, kept {}", entryCode,
                run.expected.stream().map(GeneratedFile::getFileName).toList(), run.removed, run.kept);
    }
}
