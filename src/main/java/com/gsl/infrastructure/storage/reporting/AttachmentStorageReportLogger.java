package com.gsl.infrastructure.storage.reporting;

import com.gsl.infrastructure.storage.result.SecretRedactor;
import com.gsl.infrastructure.storage.result.StorageValidationResult;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;
import com.gsl.reports.ExtentManager;
import com.gsl.reports.ReportLogger;
import com.gsl.utils.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders one "Attachment Storage Verification" table in the Extent report (and the log when no report is open). Only safe diagnostics: provider,
 * profile, namespace, a redacted key, sizes, SHA-256 comparison and the status - never a credential, URL signature or connection string.
 */
public final class AttachmentStorageReportLogger {

    private AttachmentStorageReportLogger() {}

    public static String[][] rows(StorageValidationResult r) {
        List<String[]> t = new ArrayList<>();
        t.add(new String[]{"Check", "Result"});
        t.add(new String[]{"Provider / profile", nz(r.getProviderName()) + " / " + nz(r.getProfileName())});
        t.add(new String[]{"Namespace", nz(r.getNamespace())});
        t.add(new String[]{"Object key", SecretRedactor.redact(nz(r.getObjectKey()))});
        t.add(new String[]{"Validation mode", nz(r.getMode())});
        t.add(new String[]{"Object exists", flag(r.isObjectExists())});
        t.add(new String[]{"Path matches the ERP-stored key", flag(r.isPathMatches())});
        t.add(new String[]{"Size (storage / downloaded / uploaded)", nz(r.getStorageReportedSize()) + " / " + nz(r.getDownloadedSize())
                + " / " + nz(r.getExpectedSize()) + " bytes"});
        t.add(new String[]{"Download completed", flag(r.isDownloadSuccessful())});
        t.add(new String[]{"SHA-256 comparison", r.isChecksumVerified() ? (r.isChecksumMatches() ? "MATCHED" : "MISMATCH") : "NOT VERIFIED"});
        t.add(new String[]{"File-format validation", r.isFormatChecked() ? (r.isFormatValid() ? "VALID" : "INVALID") : "NOT_REQUESTED"});
        t.add(new String[]{"Attempts / duration", r.getAttempts() + " / " + r.getDurationMillis() + " ms"});
        t.add(new String[]{"Overall", String.valueOf(r.getStatus())});
        if (r.getSafeErrorMessage() != null) {
            t.add(new String[]{"Detail", SecretRedactor.redact(r.getSafeErrorMessage())});
        }
        return t.toArray(new String[0][]);
    }

    public static void log(StorageValidationResult r) {
        String[][] table = rows(r);
        if (ExtentManager.hasTest()) {
            ReportLogger.infoLabeledTable("Attachment Storage Verification", table);
            StorageValidationStatus.Kind kind = r.getStatus() == null ? StorageValidationStatus.Kind.ERROR : r.getStatus().kind();
            String line = "Attachment storage object check: " + r.getStatus() + (r.getSafeErrorMessage() == null ? "" : " - " + r.getSafeErrorMessage());
            switch (kind) {
                case PASS -> ReportLogger.validation(line);
                case SKIP -> ReportLogger.validationWarn(line);
                default -> ReportLogger.validationError(line);
            }
        } else {
            Log.info("[Storage] {} {}", r.getStatus(), r.getSafeErrorMessage() == null ? "" : r.getSafeErrorMessage());
        }
    }

    private static String flag(boolean b) {
        return b ? "PASS" : "FAIL";
    }

    private static String nz(Object o) {
        return o == null ? "-" : String.valueOf(o);
    }
}
