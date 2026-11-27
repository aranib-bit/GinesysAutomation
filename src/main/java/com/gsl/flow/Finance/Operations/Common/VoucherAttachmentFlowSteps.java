package com.gsl.flow.Finance.Operations.Common;

import com.gsl.attachment.flow.AttachmentWorkflow;
import com.gsl.attachment.model.AttachmentReference;
import com.gsl.attachment.model.AttachmentStorageMode;
import com.gsl.attachment.storage.AttachmentStorageResolver;
import com.gsl.attachment.storage.DbAttachmentVerifier;
import com.gsl.attachment.validation.AttachmentCheck;
import com.gsl.attachment.validation.AttachmentValidationPlan;
import com.gsl.attachment.validation.AttachmentValidationResult;
import com.gsl.attachment.validation.AttachmentValidationService;
import com.gsl.config.AttachmentConfig;
import com.gsl.config.ConfigFactory;
import com.gsl.database.DatabaseManager;
import com.gsl.database.DbAvailability;
import com.gsl.database.dao.finance.FinVchMainDao;
import com.gsl.enums.VoucherDomain;
import com.gsl.file.factory.FileArtifactFactory;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.pages.pagecomponent.Finance.Operations.Common.VoucherAttachmentPanel;
import com.gsl.reports.ReportLogger;
import com.gsl.validation.CombinedValidationError;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Shared AP/AR/GV "attach a file" steps. Domain glue only: it turns config into a file spec,
 * drives the generic {@link AttachmentWorkflow} through the voucher's {@link VoucherAttachmentPanel}
 * and maps the saved voucher number to the {@code admattached_files.entry_code} (finvchmain.vchcode).
 *
 * <p>Two phases because files are staged in the UI until the voucher is saved:
 * {@link #attach} (before Save: upload + UI/METADATA checks) and {@link #verifyStored} (after Save:
 * STORAGE check against the DB). Both are no-ops unless the running test is tagged {@code AppFeature.ATTACHMENT}.
 */
public final class VoucherAttachmentFlowSteps {

    /** Before Save: listed once, then downloaded from the panel and compared byte for byte with the generated file (scenarios 2 and 8). */
    private static final Set<AttachmentCheck> PRE_SAVE = EnumSet.of(AttachmentCheck.UI, AttachmentCheck.METADATA,
            AttachmentCheck.DOWNLOAD, AttachmentCheck.INTEGRITY);

    private VoucherAttachmentFlowSteps() {}

    /** State handed from {@link #attach} to {@link #verifyStored}. */
    public static final class Run {
        final AttachmentWorkflow workflow;
        /** The file the single-file checks compare; a scenario replaces it with the latest content of the re-uploaded name. */
        GeneratedFile file;
        final AttachmentValidationPlan plan;
        /** Multi-file scenario outcome: what must be stored after Save, what must be gone, what existed before and must stay. */
        final java.util.List<GeneratedFile> expected = new java.util.ArrayList<>();
        final java.util.List<String> removed = new java.util.ArrayList<>();
        final java.util.List<String> kept = new java.util.ArrayList<>();
        /** Every file the scenario generated (for cleanup). */
        final java.util.List<GeneratedFile> generated = new java.util.ArrayList<>();

        Run(AttachmentWorkflow workflow, GeneratedFile file, AttachmentValidationPlan plan) {
            this.workflow = workflow;
            this.file = file;
            this.plan = plan;
        }
    }

    /** On only inside a test tagged {@link com.gsl.enums.AppFeature#ATTACHMENT} (see {@code CurrentTest}); every other test that
     *  shares the same voucher flow never attaches. The old global {@code attachment.enabled} flag no longer decides this. */
    public static boolean enabled() {
        return com.gsl.execution.CurrentTest.has(com.gsl.enums.AppFeature.ATTACHMENT);
    }

    /** Before Save: generate, upload, then UI + METADATA validation (soft - never aborts the flow). */
    public static void attach(VoucherSaveCtx ctx, VoucherDomain domain, VoucherAttachmentPanel panel) {
        attach(ctx, domain, panel, null);
    }

    /** As above, with the voucher under test so a PDF document carries its party, date, reference and payment instrument. */
    public static void attach(VoucherSaveCtx ctx, VoucherDomain domain, VoucherAttachmentPanel panel,
                              com.gsl.testdata.dto.VoucherReportData data) {
        if (!enabled()) {
            return;
        }
        VoucherSaveFlowSteps.softStep(ctx, "Attach File", CombinedValidationError.Kind.OTHER, () -> {
            AttachmentConfig c = cfg();
            AttachmentValidationPlan plan = AttachmentValidationPlan.fromProfile(c.validationProfile());
            AttachmentWorkflow wf = new AttachmentWorkflow(new FileArtifactFactory(),
                    new AttachmentValidationService(resolver(c)));
            long seed = c.randomSeed() != 0 ? c.randomSeed() : System.nanoTime();
            FileFormat format = FileFormat.valueOf(c.fileFormat().trim().toUpperCase(Locale.ROOT));
            FileSpec.FileSpecBuilder spec = FileSpec.builder().format(format).fileNamePrefix(domain.name() + "_ATTACH")
                    .contentProfile(c.contentProfile()).recordCount(c.recordCount()).randomSeed(seed);
            if (format == FileFormat.PDF || format == FileFormat.PNG || format == FileFormat.JPG || format == FileFormat.DOCX) {
                com.gsl.docsim.model.AttachmentSubject subject = enrich(FinanceAttachmentSubjectFactory.from(domain, data), data);
                String page = switch (domain) {
                    case AP -> c.docTypeAp();
                    case AR -> c.docTypeAr();
                    case GV -> c.docTypeGv();
                    default -> "";
                };
                String configured = FinanceAttachmentSubjectFactory.configuredType(data, c.docTypeByScenario(), page, c.docType());
                com.gsl.docsim.model.AttachmentType docType = FinanceAttachmentSubjectFactory.resolveType(configured, subject,
                        format == FileFormat.DOCX ? com.gsl.docsim.renderer.DocxRenderer::supports : com.gsl.docsim.model.AttachmentType::hasTemplate);
                spec.param("docType", docType.name()).param("qr", String.valueOf(c.qrEnabled())).param("barcode", String.valueOf(c.barcodeEnabled())).param("logo", String.valueOf(c.logoEnabled()))
                        .param("signature", String.valueOf(c.signatureEnabled())).param("page.size", c.pageSize())
                        .param("render.dpi", String.valueOf(c.renderDpi())).param("scan.enabled", String.valueOf(c.scanEnabled()))
                        .param("scan.rotation.max.degrees", String.valueOf(c.scanRotationMaxDegrees()))
                        .param("scan.blur.enabled", String.valueOf(c.scanBlurEnabled())).param("scan.blur.radius", String.valueOf(c.scanBlurRadius()))
                        .param("scan.noise.enabled", String.valueOf(c.scanNoiseEnabled())).param("scan.noise.level", String.valueOf(c.scanNoiseLevel()))
                        .param("scan.shadow.enabled", String.valueOf(c.scanShadowEnabled())).param("scan.crop.enabled", String.valueOf(c.scanCropEnabled()))
                        .param("scan.texture.enabled", String.valueOf(c.scanTextureEnabled())).param("scan.jpeg.quality", String.valueOf(c.scanJpegQuality()))
                        .param("watermark.enabled", String.valueOf(c.watermarkEnabled())).param("watermark.text", c.watermarkText());
                subject.toParameters().forEach(spec::param);
                ReportLogger.business("Attachment document type {} for {} (seed {})", docType, domain, seed);
            }
            GeneratedFile file = wf.generate(spec.build());
            Run run = new Run(wf, file, plan);
            run.generated.add(file);
            ctx.attachment = run;

            boolean multi = "MULTI".equalsIgnoreCase(c.scenario().trim());
            if (multi) {
                try {
                    VoucherAttachmentScenarios.run(wf, panel, run, spec, seed, domain.name() + "_ATTACH");
                } catch (RuntimeException | AssertionError scenarioFailure) {
                    // Leave the voucher window usable: an open modal Upload File window made every later step time out (7 minutes in the
                    // first live run, "click intercepted") and hid the real failure.
                    try {
                        panel.close();
                    } catch (RuntimeException ignored) {
                        // best effort
                    }
                    throw scenarioFailure;
                }
            } else {
                wf.upload(panel, file);
            }
            file = run.file;   // a scenario may have replaced the latest content of the name
            AttachmentValidationResult r = wf.validate(panel, reference(domain, null, file), file,
                    subset(plan, PRE_SAVE));
            panel.close();
            if (!r.passed()) {
                throw new AssertionError("Attachment pre-save validation failed: " + r.summary());
            }
        });
    }

    /** After Save: STORAGE check (admattached_files) for the saved voucher, then file cleanup. */
    public static void verifyStored(VoucherSaveCtx ctx, VoucherDomain domain) {
        Run run = ctx.attachment;
        if (run == null || !run.plan.includes(AttachmentCheck.STORAGE) || ctx.docNo == null) {
            return;
        }
        boolean[] ok = {false};
        VoucherSaveFlowSteps.softStep(ctx, "Attachment Storage Validation", CombinedValidationError.Kind.DATABASE, () -> {
            String entryCode = DbAvailability.isAvailable()
                    ? String.valueOf(DatabaseManager.getJdbi().onDemand(FinVchMainDao.class)
                            .findVchcodeBySchemeDocno(ctx.docNo))
                    : null;
            AttachmentValidationResult r = run.workflow.validate(null, reference(domain, entryCode, run.file),
                    run.file, AttachmentValidationPlan.of(AttachmentCheck.STORAGE));
            ReportLogger.db("Attachment storage check for voucher {} (entry_code={}): {}", ctx.docNo, entryCode,
                    r.summary());
            if (!r.passed()) {
                throw new AssertionError("Attachment storage validation failed: " + r.summary());
            }
            ok[0] = true;
        });
        // Object-level proof (cloud storage): the BYTES in the storage account have the uploaded file's size and SHA-256. Off unless
        // storage.enabled=yes; SKIPs (never a false PASS) when it cannot verify; credentials/network problems are ERRORs, not "missing".
        if (DbAvailability.parseFlag(com.gsl.config.ConfigFactory.getStorageConfig().enabled())) {
            VoucherSaveFlowSteps.softStep(ctx, "Attachment Object Validation", CombinedValidationError.Kind.DATABASE, () -> {
                String entryCode = DbAvailability.isAvailable()
                        ? String.valueOf(DatabaseManager.getJdbi().onDemand(FinVchMainDao.class).findVchcodeBySchemeDocno(ctx.docNo))
                        : null;
                com.gsl.attachment.validation.AttachmentCheckResult c =
                        new com.gsl.attachment.storage.ObjectStorageVerifier().verify(reference(domain, entryCode, run.file, ctx.docNo), run.file);
                String line = "Attachment object check for voucher " + ctx.docNo + " (entry_code=" + entryCode + "): " + c.getStatus()
                        + (c.getDetail() == null ? "" : " - " + c.getDetail());
                switch (c.getStatus()) {
                    case PASS -> ReportLogger.validation(line);
                    case SKIP -> ReportLogger.validationWarn(line);
                    default -> throw new AssertionError(line);
                }
            });
        }
        // Scenario 3 (and 5, 15): the saved bytes as the application serves them, for every stored row of each uploaded name.
        VoucherSaveFlowSteps.softStep(ctx, "Attachment Download After Save", CombinedValidationError.Kind.DATABASE, () -> {
            String entryCode = DbAvailability.isAvailable()
                    ? String.valueOf(DatabaseManager.getJdbi().onDemand(FinVchMainDao.class).findVchcodeBySchemeDocno(ctx.docNo))
                    : null;
            VoucherAttachmentScenarios.verifySavedContents(run, entryCode);
        });
        if (!run.expected.isEmpty() || !run.removed.isEmpty()) {
            VoucherSaveFlowSteps.softStep(ctx, "Attachment Multi-file Validation", CombinedValidationError.Kind.DATABASE, () -> {
                String entryCode = DbAvailability.isAvailable()
                        ? String.valueOf(DatabaseManager.getJdbi().onDemand(FinVchMainDao.class).findVchcodeBySchemeDocno(ctx.docNo))
                        : null;
                VoucherAttachmentScenarios.verifyStoredRows(run, entryCode);
            });
        }
        if (ok[0] || !cfg().keepFilesOnFailure()) {
            run.generated.forEach(run.workflow::cleanup);
            run.workflow.cleanup(run.file);
        }
    }

    /** Master data of the voucher's first sub-ledger (DB only): the document then carries that party's real GSTIN/PAN/address/bank. */
    private static com.gsl.docsim.model.AttachmentSubject enrich(com.gsl.docsim.model.AttachmentSubject subject,
                                                                  com.gsl.testdata.dto.VoucherReportData data) {
        if (data == null || subject.partyId() == null || subject.partyId().isBlank() || !DbAvailability.isAvailable()) return subject;
        try {
            com.gsl.model.finance.FinSl master = DatabaseManager.getJdbi().onDemand(com.gsl.database.dao.finance.FinSlDao.class).findBySlid(subject.partyId());
            if (master == null) {
                ReportLogger.business("Attachment party master not found for slid {}: document details are generated", subject.partyId());
                return subject;
            }
            ReportLogger.business("Attachment document uses master data of sub-ledger {} (GSTIN {}, PAN {}); blank master fields are generated",
                    subject.partyId(), master.getCpGstinNo(), master.getPan());
            return FinanceAttachmentSubjectFactory.withMaster(subject, master);
        } catch (RuntimeException e) {
            ReportLogger.business("Attachment party master lookup failed ({}): document details are generated", e.getMessage());
            return subject;
        }
    }

    private static AttachmentReference reference(VoucherDomain domain, String entryCode, GeneratedFile file) {
        return reference(domain, entryCode, file, null);
    }

    private static AttachmentReference reference(VoucherDomain domain, String entryCode, GeneratedFile file, String docNo) {
        String type = switch (domain) {
            case AP -> cfg().entryTypeAp();
            case AR -> cfg().entryTypeAr();
            case GV -> cfg().entryTypeGv();
            default -> "";
        };
        return AttachmentReference.builder()
                .documentType(domain.name() + "_VOUCHER").documentNumber(docNo).entryCode(entryCode)
                .entryType(type == null || type.isBlank() ? null : type.trim())
                .fileName(file.getFileName()).build();
    }

    private static AttachmentValidationPlan subset(AttachmentValidationPlan plan, Set<AttachmentCheck> allowed) {
        Set<AttachmentCheck> s = EnumSet.noneOf(AttachmentCheck.class);
        plan.checks().stream().filter(allowed::contains).forEach(s::add);
        return new AttachmentValidationPlan(s);
    }

    private static AttachmentStorageResolver resolver(AttachmentConfig c) {
        return new AttachmentStorageResolver(AttachmentStorageMode.valueOf(c.storageMode().trim().toUpperCase(Locale.ROOT)))
                .register(new DbAttachmentVerifier());
    }

    private static AttachmentConfig cfg() {
        return ConfigFactory.getAttachmentConfig();
    }
}
