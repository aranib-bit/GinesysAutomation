package com.tests.attachment;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.gsl.docsim.codes.QrCodes;
import com.gsl.docsim.model.AttachmentSubject;
import com.gsl.docsim.model.AttachmentType;
import com.gsl.docsim.model.DocumentModel;
import com.gsl.docsim.provider.AmountInWords;
import com.gsl.docsim.provider.DocumentModelFactory;
import com.gsl.docsim.provider.IndianFormat;
import com.gsl.file.factory.FileArtifactFactory;
import com.gsl.file.model.FileFormat;
import com.gsl.file.model.FileSpec;
import com.gsl.file.model.GeneratedFile;
import com.gsl.utils.Faker.party.IndianIdentifiers;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.testng.annotations.Test;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** Document simulation engine (Part A, Phase 1): formatting, model determinism and validity, rendered PDF content, QR round-trip. */
public class DocumentSimulationUnitTest {

    private static AttachmentSubject subject() {
        return new AttachmentSubject("AP", "Sharma Traders", "SL1", new BigDecimal("118000.50"), LocalDate.of(2026, 5, 14), "INV/26/0042",
                "Advance against PO", "NEFT", "UTR123456789012", null, "HDFC Bank", "Kolkata HO", null, null, null, "Kolkata", null, null, null);
    }

    @Test
    public void amountInWordsUsesIndianNumbering() {
        assertEquals(AmountInWords.rupees(new BigDecimal("120050.50")), "Rupees One Lakh Twenty Thousand and Fifty and Fifty Paise Only");
        assertEquals(AmountInWords.rupees(new BigDecimal("0")), "Rupees Zero Only");
        assertEquals(AmountInWords.rupees(new BigDecimal("12345678")), "Rupees One Crore Twenty Three Lakh Forty Five Thousand Six Hundred and Seventy Eight Only");
    }

    @Test
    public void numbersAreGroupedTheIndianWay() {
        IndianFormat f = new IndianFormat();
        assertEquals(f.number(new BigDecimal("1234567.5")), "12,34,567.50");
        assertEquals(f.number(new BigDecimal("999")), "999.00");
        assertEquals(f.number(new BigDecimal("100000")), "1,00,000.00");
    }

    @Test
    public void modelIsDeterministicValidAndConsistent() {
        DocumentModel a = DocumentModelFactory.build(AttachmentType.PURCHASE_INVOICE, subject(), 42);
        DocumentModel b = DocumentModelFactory.build(AttachmentType.PURCHASE_INVOICE, subject(), 42);
        assertEquals(a, b, "same seed + subject => same model");
        assertTrue(IndianIdentifiers.isValidGstin(a.getIssuer().getGstin()));
        assertTrue(IndianIdentifiers.isValidGstin(a.getRecipient().getGstin()));
        assertEquals(a.getIssuer().getName(), "Sharma Traders");
        assertEquals(a.getTotal(), new BigDecimal("118000.50"));
        BigDecimal items = a.getItems().stream().map(DocumentModel.LineItem::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(items, a.getTaxableAmount(), "line items sum to the taxable value");
        assertEquals(a.getTaxableAmount().add(a.getCgst()).add(a.getSgst()).add(a.getIgst()), a.getTotal(), "taxable + tax = total");
    }

    @Test
    public void emptySubjectStillGivesACompleteModel() {
        DocumentModel m = DocumentModelFactory.build(AttachmentType.NEFT_RECEIPT, AttachmentSubject.empty(), 7);
        assertTrue(m.getTotal().signum() > 0);
        assertTrue(IndianIdentifiers.isValidGstin(m.getIssuer().getGstin()));
        assertTrue(m.getDocumentNumber() != null && !m.getDocumentNumber().isBlank());
    }

    @Test
    public void subjectSurvivesTheParameterMap() {
        AttachmentSubject s = subject();
        assertEquals(AttachmentSubject.fromParameters(s.toParameters()), s);
    }

    @Test
    public void everyPhase1TypeRendersAPdfWithTheSubjectsDataIncludingTheRupeeSign() throws Exception {
        for (AttachmentType type : new AttachmentType[]{AttachmentType.PURCHASE_INVOICE, AttachmentType.NEFT_RECEIPT,
                AttachmentType.UPI_RECEIPT, AttachmentType.CANCELLED_CHEQUE}) {
            assertTrue(type.hasTemplate(), "template present for " + type);
            GeneratedFile f = new FileArtifactFactory().generate(FileSpec.builder().format(FileFormat.PDF).fileNamePrefix("T_" + type)
                    .param("docType", type.name()).randomSeed(5).contentParameters(subject().toParameters()).build());
            try {
                assertTrue(f.getSizeInBytes() > 1000, type + " is a real file");
                byte[] bytes = Files.readAllBytes(f.getPath());
                assertEquals(new String(bytes, 0, 5), "%PDF-");
                try (PDDocument pdf = Loader.loadPDF(bytes)) {
                    String text = new PDFTextStripper().getText(pdf);
                    assertTrue(text.contains("118,000.50") || text.contains("1,18,000.50"), type + " shows the amount: " + text);
                    assertTrue(text.contains("₹"), type + " renders the rupee sign");
                    if (type == AttachmentType.PURCHASE_INVOICE) {
                        assertTrue(text.contains("Sharma Traders") && text.contains("INV/26/0042"), "invoice carries party + reference");
                    }
                }
            } finally {
                // samples kept under target/ (gitignored) for a visual check
                Path keep = Path.of("target", "docsim-samples");
                Files.createDirectories(keep);
                Files.copy(f.getPath(), keep.resolve(type + ".pdf"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                FileArtifactFactory.cleanup(f);
            }
        }
    }

    @Test
    public void qrCodeDecodesBackToItsPayload() throws Exception {
        String payload = "INV:42|AMT:118000.50";
        var image = ImageIO.read(new ByteArrayInputStream(QrCodes.png(payload, 220)));
        var result = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image))));
        assertEquals(result.getText(), payload);
    }

    private static GeneratedFile image(FileFormat format, long seed, java.util.Map<String, String> extra) {
        FileSpec.FileSpecBuilder b = FileSpec.builder().format(format).fileNamePrefix("IMG").param("docType", "PURCHASE_INVOICE").randomSeed(seed)
                .contentParameters(subject().toParameters());
        extra.forEach(b::param);
        return new FileArtifactFactory().generate(b.build());
    }

    @Test
    public void pngAndJpegAreRealImagesAndDeterministicForASeed() throws Exception {
        for (FileFormat f : new FileFormat[]{FileFormat.PNG, FileFormat.JPG}) {
            GeneratedFile a = image(f, 11, java.util.Map.of());
            GeneratedFile b = image(f, 11, java.util.Map.of());
            GeneratedFile c = image(f, 12, java.util.Map.of());
            try {
                var img = ImageIO.read(a.getPath().toFile());
                assertTrue(img != null && img.getWidth() > 800 && img.getHeight() > 1000, f + " decodes as a page-sized image");
                assertEquals(a.getSha256(), b.getSha256(), f + ": same seed => identical bytes");
                assertTrue(!a.getSha256().equals(c.getSha256()), f + ": a different seed gives a different scan");
                assertTrue(a.getFileName().endsWith("." + f.getExtension()));
                Path keep = Path.of("target", "docsim-samples");
                Files.createDirectories(keep);
                Files.copy(a.getPath(), keep.resolve("SCANNED_INVOICE." + f.getExtension()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally {
                FileArtifactFactory.cleanup(a);
                FileArtifactFactory.cleanup(b);
                FileArtifactFactory.cleanup(c);
            }
        }
    }

    @Test
    public void scanSwitchChangesTheImageAndTheQrStaysReadableOnACleanRender() throws Exception {
        GeneratedFile scanned = image(FileFormat.PNG, 3, java.util.Map.of());
        GeneratedFile clean = image(FileFormat.PNG, 3, java.util.Map.of("scan.enabled", "false"));
        try {
            assertTrue(!scanned.getSha256().equals(clean.getSha256()), "scan effects change the pixels");
            var img = ImageIO.read(clean.getPath().toFile());
            var result = new com.google.zxing.MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(img))));
            assertTrue(result.getText().startsWith("INV:INV/26/0042"), "the invoice QR decodes from the rasterised page: " + result.getText());
        } finally {
            FileArtifactFactory.cleanup(scanned);
            FileArtifactFactory.cleanup(clean);
        }
    }

    @Test
    public void barcodeEncodesTheDocumentNumber() throws Exception {
        var img = ImageIO.read(new ByteArrayInputStream(com.gsl.docsim.codes.Barcodes.png("INV/26/0042", 360, 60)));
        var result = new com.google.zxing.MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(img))));
        assertEquals(result.getText(), "INV/26/0042");
    }

    @Test
    public void everyDocxTypeIsAReopenableWordFileCarryingTheSubjectsData() throws Exception {
        for (AttachmentType type : com.gsl.docsim.renderer.DocxRenderer.SUPPORTED) {
            GeneratedFile f = new FileArtifactFactory().generate(FileSpec.builder().format(FileFormat.DOCX).fileNamePrefix("W_" + type)
                    .param("docType", type.name()).randomSeed(9).contentParameters(subject().toParameters()).build());
            try (var in = Files.newInputStream(f.getPath()); var doc = new org.apache.poi.xwpf.usermodel.XWPFDocument(in)) {
                String text = new org.apache.poi.xwpf.extractor.XWPFWordExtractor(doc).getText();
                assertTrue(text.contains("SHARMA TRADERS"), type + " carries the issuer letterhead");
                assertTrue(text.contains("118,000.50") || text.contains("1,18,000.50"), type + " shows the amount: " + text);
                assertTrue(text.contains("₹"), type + " shows the rupee sign");
                assertTrue(text.contains("INV/26/0042") || text.contains("QTN") || type == AttachmentType.AGREEMENT || type == AttachmentType.LETTERHEAD,
                        type + " carries a document number");
                Path keep = Path.of("target", "docsim-samples");
                Files.createDirectories(keep);
                Files.copy(f.getPath(), keep.resolve(type + ".docx"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally {
                FileArtifactFactory.cleanup(f);
            }
        }
    }

    @Test
    public void allTwentyOneTypesRenderAPdfWithTheirKeyContent() throws Exception {
        for (AttachmentType type : AttachmentType.values()) {
            assertTrue(type.hasTemplate(), "template present for " + type);
            GeneratedFile f = new FileArtifactFactory().generate(FileSpec.builder().format(FileFormat.PDF).fileNamePrefix("ALL_" + type)
                    .param("docType", type.name()).randomSeed(21).contentParameters(subject().toParameters()).build());
            try {
                try (PDDocument pdf = Loader.loadPDF(Files.readAllBytes(f.getPath()))) {
                    String text = new PDFTextStripper().getText(pdf);
                    assertTrue(pdf.getNumberOfPages() >= 1, type + " has a page");
                    boolean showsAmount = switch (type) {
                        case GST_CERTIFICATE, PAN_CARD, BANK_STATEMENT, LETTERHEAD, DELIVERY_CHALLAN, PACKING_LIST -> false;
                        default -> true;
                    };
                    if (showsAmount) assertTrue(text.contains("1,18,000.50") || text.contains("118,000.50"), type + " shows the amount: " + text);
                    if (type == AttachmentType.GST_CERTIFICATE) assertTrue(text.contains("Sharma Traders") && text.contains("Not an official record"), type + " text: " + text);
                    if (type == AttachmentType.PAN_CARD) assertTrue(text.contains("Not an official record"), type + " is marked as a sample");
                    if (type == AttachmentType.BANK_STATEMENT) assertTrue(text.contains("Statement of Account") && text.contains("Balance"), type + " has the ledger");
                    if (type == AttachmentType.LETTERHEAD || type == AttachmentType.AGREEMENT) assertTrue(text.contains("Sharma Traders"), type + " names the issuer");
                }
                Path keep = Path.of("target", "docsim-samples");
                Files.createDirectories(keep);
                Files.copy(f.getPath(), keep.resolve("ALL_" + type + ".pdf"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally {
                FileArtifactFactory.cleanup(f);
            }
        }
    }

    @Test
    public void logoSignatureAndPageSizeFollowTheirSwitches() throws Exception {
        java.util.Map<String, String> off = java.util.Map.of("logo", "false", "signature", "false", "page.size", "A5");
        FileSpec.FileSpecBuilder b = FileSpec.builder().format(FileFormat.PDF).fileNamePrefix("OPT").param("docType", "PURCHASE_INVOICE").randomSeed(4)
                .contentParameters(subject().toParameters());
        GeneratedFile on = new FileArtifactFactory().generate(b.build());
        off.forEach(b::param);
        GeneratedFile plain = new FileArtifactFactory().generate(b.build());
        try (PDDocument a = Loader.loadPDF(Files.readAllBytes(on.getPath())); PDDocument c = Loader.loadPDF(Files.readAllBytes(plain.getPath()))) {
            assertTrue(a.getPage(0).getMediaBox().getWidth() > c.getPage(0).getMediaBox().getWidth(), "A4 is wider than A5");
            assertTrue(on.getSizeInBytes() > plain.getSizeInBytes(), "logo + signature images add bytes");
        } finally {
            FileArtifactFactory.cleanup(on);
            FileArtifactFactory.cleanup(plain);
        }
    }

    @Test
    public void everyTypeIsDeterministicForASeedAndDocxCoversTheEditableOnes() {
        for (AttachmentType type : AttachmentType.values()) {
            assertEquals(DocumentModelFactory.build(type, subject(), 5), DocumentModelFactory.build(type, subject(), 5), type + " determinism");
        }
        assertTrue(com.gsl.docsim.renderer.DocxRenderer.supports(AttachmentType.PURCHASE_ORDER));
        assertTrue(!com.gsl.docsim.renderer.DocxRenderer.supports(AttachmentType.PAN_CARD));
    }

    @Test
    public void documentTypeIsChosenRowThenScenarioThenPageThenGlobal() {
        var data = new com.gsl.testdata.dto.VoucherReportData() {
            public com.gsl.testdata.MasterTestData getMasterTestData() { return null; }
            public com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherDocumentHeader getDocumentInformation() { return null; }
            public java.util.List<? extends com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherSubLedgerRow> getSubLedgerInformationList() { return java.util.List.of(); }
            public java.util.List<? extends com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherSelectDocRow> getSelectDocumentList() { return java.util.List.of(); }
            public java.util.List<? extends com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherPaymentInfo> getPaymentInformationList() { return java.util.List.of(); }
            public boolean isNeedsPaymentInfoWarning() { return false; }
            public com.gsl.utils.dataprovider.fixture.finance.NegativeValidation getExpectedValidation() { return null; }
            public java.util.List<String> getDbGatheringLog() { return java.util.List.of(); }
            public String getScenarioTypeLabel() { return "MIXED_TYPES"; }
        };
        var f = com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.class;
        assertEquals(com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.configuredType(data, "ADVANCE=BANK_ADVICE; mixed_types = HOTEL_BILL", "PAN_CARD", "SALES_INVOICE"), "HOTEL_BILL", "scenario beats page");
        assertEquals(com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.configuredType(data, "ADVANCE=BANK_ADVICE", "PAN_CARD", "SALES_INVOICE"), "PAN_CARD", "page beats global");
        assertEquals(com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.configuredType(data, "", "", "SALES_INVOICE"), "SALES_INVOICE");
        assertEquals(com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.configuredType(data, "", "", "AUTO"), "AUTO");
        var rowWins = new com.gsl.testdata.dto.VoucherReportData() {
            public com.gsl.testdata.MasterTestData getMasterTestData() { return null; }
            public com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherDocumentHeader getDocumentInformation() { return null; }
            public java.util.List<? extends com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherSubLedgerRow> getSubLedgerInformationList() { return java.util.List.of(); }
            public java.util.List<? extends com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherSelectDocRow> getSelectDocumentList() { return java.util.List.of(); }
            public java.util.List<? extends com.gsl.testdata.Finance.Operations.Vouchers.Common.VoucherPaymentInfo> getPaymentInformationList() { return java.util.List.of(); }
            public boolean isNeedsPaymentInfoWarning() { return false; }
            public com.gsl.utils.dataprovider.fixture.finance.NegativeValidation getExpectedValidation() { return null; }
            public java.util.List<String> getDbGatheringLog() { return java.util.List.of(); }
            public String getScenarioTypeLabel() { return "MIXED_TYPES"; }
            public String getAttachmentDocType() { return "LETTERHEAD"; }
        };
        assertEquals(com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.configuredType(rowWins, "MIXED_TYPES=HOTEL_BILL", "PAN_CARD", "SALES_INVOICE"), "LETTERHEAD", "the row's own value wins");
    }

    @Test
    public void masterDataFillsTheDocumentAndBlankMasterFieldsStayGenerated() {
        com.gsl.model.finance.FinSl master = new com.gsl.model.finance.FinSl();
        String pan = IndianIdentifiers.companyPan(new java.util.Random(1));
        master.setPan(pan);
        master.setCpGstinNo(IndianIdentifiers.gstin("19", pan, 1));
        master.setBaddr("12 Park Street");
        master.setBcity("Kolkata");
        master.setBpin("700016");
        master.setBankname("State Bank of India");
        master.setBankaccountno("30011223344");
        master.setBankifccode("SBIN0001234");
        var enriched = com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.withMaster(subject(), master);
        DocumentModel m = DocumentModelFactory.build(AttachmentType.PURCHASE_INVOICE, enriched, 1);
        assertEquals(m.getIssuer().getGstin(), master.getCpGstinNo(), "the party's real GSTIN is on the document");
        assertEquals(m.getIssuer().getPan(), pan);
        assertEquals(m.getBank().getAccountNo(), "30011223344");
        assertEquals(m.getBank().getIfsc(), "SBIN0001234");
        assertEquals(m.getIssuer().getName(), "Sharma Traders", "the voucher's party name is kept");

        DocumentModel blank = DocumentModelFactory.build(AttachmentType.PURCHASE_INVOICE,
                com.gsl.flow.Finance.Operations.Common.FinanceAttachmentSubjectFactory.withMaster(subject(), new com.gsl.model.finance.FinSl()), 1);
        assertTrue(IndianIdentifiers.isValidGstin(blank.getIssuer().getGstin()), "an empty master falls back to a valid generated GSTIN");
    }
}
