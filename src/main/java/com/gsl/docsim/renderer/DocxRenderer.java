package com.gsl.docsim.renderer;

import com.gsl.docsim.model.AttachmentType;
import com.gsl.docsim.model.DocumentModel;
import com.gsl.docsim.provider.IndianFormat;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Set;

/**
 * Editable Word (.docx) rendering of a {@link DocumentModel} with Apache POI XWPF (no template files: the document is built from the model, so
 * the same content as the PDF). Supports the business documents users keep editable: invoice, quotation, purchase order, letterhead, agreement.
 */
public final class DocxRenderer {

    public static final Set<AttachmentType> SUPPORTED = EnumSet.of(AttachmentType.PURCHASE_INVOICE, AttachmentType.VENDOR_QUOTATION,
            AttachmentType.PURCHASE_ORDER, AttachmentType.LETTERHEAD, AttachmentType.AGREEMENT);

    private static final String FONT = "Arial";
    private static final IndianFormat FMT = new IndianFormat();

    private DocxRenderer() {}

    public static boolean supports(AttachmentType type) {
        return SUPPORTED.contains(type);
    }

    public static void render(DocumentModel m, Path target) {
        if (!supports(m.getType())) throw new IllegalArgumentException("No DOCX layout for " + m.getType());
        try (XWPFDocument doc = new XWPFDocument(); OutputStream out = Files.newOutputStream(target)) {
            // fixed metadata: the same model never differs by wall-clock time
            doc.getProperties().getCoreProperties().setCreated(m.getDocumentDate() + "T00:00:00Z");
            doc.getProperties().getCoreProperties().setModified(m.getDocumentDate() + "T00:00:00Z");
            doc.getProperties().getCoreProperties().setTitle(m.getTitle() + " " + m.getDocumentNumber());
            letterhead(doc, m);
            switch (m.getType()) {
                case LETTERHEAD -> letter(doc, m);
                case AGREEMENT -> agreement(doc, m);
                default -> commercial(doc, m);
            }
            doc.write(out);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write DOCX " + target, e);
        }
    }

    // ---- layouts ----------------------------------------------------------------------------------------------------------------------

    private static void letterhead(XWPFDocument doc, DocumentModel m) {
        DocumentModel.Party p = m.getIssuer();
        para(doc, ParagraphAlignment.LEFT, p.getName().toUpperCase(), 16, true);
        para(doc, ParagraphAlignment.LEFT, p.getAddress() + ", " + p.getCity() + " - " + p.getPin(), 9, false);
        para(doc, ParagraphAlignment.LEFT, "GSTIN: " + p.getGstin() + "   PAN: " + p.getPan(), 9, false);
        para(doc, ParagraphAlignment.LEFT, "Ph: " + p.getPhone() + " | " + p.getEmail(), 9, false);
        para(doc, ParagraphAlignment.LEFT, "______________________________________________________________________________", 9, false);
    }

    private static void commercial(XWPFDocument doc, DocumentModel m) {
        String title = switch (m.getType()) {
            case VENDOR_QUOTATION -> "QUOTATION";
            case PURCHASE_ORDER -> "PURCHASE ORDER";
            default -> "TAX INVOICE";
        };
        String numberLabel = switch (m.getType()) {
            case VENDOR_QUOTATION -> "Quotation No";
            case PURCHASE_ORDER -> "PO No";
            default -> "Invoice No";
        };
        String dueLabel = switch (m.getType()) {
            case VENDOR_QUOTATION -> "Valid till";
            case PURCHASE_ORDER -> "Delivery by";
            default -> "Due";
        };
        para(doc, ParagraphAlignment.CENTER, title, 14, true);
        XWPFTable head = doc.createTable(1, 2);
        cell(head, 0, 0, "To: " + m.getRecipient().getName() + "\n" + m.getRecipient().getAddress() + ", " + m.getRecipient().getCity()
                + "\nGSTIN: " + m.getRecipient().getGstin(), false);
        cell(head, 0, 1, numberLabel + ": " + m.getDocumentNumber() + "\nDate: " + FMT.date(m.getDocumentDate()) + "\n" + dueLabel + ": "
                + FMT.date(m.getDueDate()), false);

        para(doc, ParagraphAlignment.LEFT, "", 6, false);
        XWPFTable t = doc.createTable(1 + m.getItems().size(), 6);
        String[] heads = {"#", "Description", "HSN", "Qty", "Rate", "Amount"};
        for (int c = 0; c < heads.length; c++) cell(t, 0, c, heads[c], true);
        int row = 1;
        for (DocumentModel.LineItem it : m.getItems()) {
            cell(t, row, 0, String.valueOf(it.getSerial()), false);
            cell(t, row, 1, it.getDescription(), false);
            cell(t, row, 2, it.getHsn(), false);
            cell(t, row, 3, String.valueOf(it.getQuantity()), false);
            cell(t, row, 4, FMT.number(it.getRate()), false);
            cell(t, row, 5, FMT.number(it.getAmount()), false);
            row++;
        }
        para(doc, ParagraphAlignment.LEFT, "", 6, false);
        para(doc, ParagraphAlignment.RIGHT, "Taxable value: " + FMT.number(m.getTaxableAmount()), 10, false);
        if (m.getCgst().signum() != 0) {
            para(doc, ParagraphAlignment.RIGHT, "CGST @ " + m.getGstRate().divide(java.math.BigDecimal.valueOf(2)) + "%: " + FMT.number(m.getCgst()), 10, false);
            para(doc, ParagraphAlignment.RIGHT, "SGST @ " + m.getGstRate().divide(java.math.BigDecimal.valueOf(2)) + "%: " + FMT.number(m.getSgst()), 10, false);
        }
        if (m.getIgst().signum() != 0) para(doc, ParagraphAlignment.RIGHT, "IGST @ " + m.getGstRate() + "%: " + FMT.number(m.getIgst()), 10, false);
        para(doc, ParagraphAlignment.RIGHT, "Total: " + FMT.money(m.getTotal()), 12, true);
        para(doc, ParagraphAlignment.LEFT, "Amount in words: " + m.getAmountInWords(), 10, true);
        para(doc, ParagraphAlignment.LEFT, "Bank: " + m.getBank().getBankName() + " | A/c " + m.getBank().getAccountNo() + " | IFSC " + m.getBank().getIfsc(), 9, false);
        if (m.getRemarks() != null) para(doc, ParagraphAlignment.LEFT, "Remarks: " + m.getRemarks(), 9, false);
        para(doc, ParagraphAlignment.RIGHT, "For " + m.getIssuer().getName() + "\n\nAuthorised Signatory", 9, false);
    }

    private static void letter(XWPFDocument doc, DocumentModel m) {
        para(doc, ParagraphAlignment.LEFT, "Ref: " + m.getDocumentNumber() + "                                   Date: " + FMT.longDate(m.getDocumentDate()), 10, false);
        para(doc, ParagraphAlignment.LEFT, "To,\n" + m.getRecipient().getName() + "\n" + m.getRecipient().getAddress() + ", " + m.getRecipient().getCity(), 10, false);
        para(doc, ParagraphAlignment.LEFT, "Subject: Confirmation of payment of " + FMT.money(m.getTotal()), 10, true);
        para(doc, ParagraphAlignment.LEFT, "Dear Sir/Madam,", 10, false);
        para(doc, ParagraphAlignment.LEFT, "This is to confirm that an amount of " + FMT.money(m.getTotal()) + " (" + m.getAmountInWords()
                + ") is payable to " + m.getIssuer().getName() + " against reference " + m.getDocumentNumber() + " dated " + FMT.date(m.getDocumentDate())
                + (m.getRemarks() == null ? "." : ", towards " + m.getRemarks() + "."), 10, false);
        para(doc, ParagraphAlignment.LEFT, "Kindly arrange to credit the amount to " + m.getBank().getBankName() + ", A/c " + m.getBank().getAccountNo()
                + ", IFSC " + m.getBank().getIfsc() + ".", 10, false);
        para(doc, ParagraphAlignment.LEFT, "Yours faithfully,\n\n" + m.getIssuer().getName() + "\nAuthorised Signatory", 10, false);
    }

    private static void agreement(XWPFDocument doc, DocumentModel m) {
        para(doc, ParagraphAlignment.CENTER, "SUPPLY AGREEMENT", 14, true);
        para(doc, ParagraphAlignment.LEFT, "This Agreement No. " + m.getDocumentNumber() + " is made on " + FMT.longDate(m.getDocumentDate()) + " between "
                + m.getIssuer().getName() + " (GSTIN " + m.getIssuer().getGstin() + "), " + m.getIssuer().getCity() + " (the \"Supplier\") and "
                + m.getRecipient().getName() + ", " + m.getRecipient().getCity() + " (the \"Buyer\").", 10, false);
        String[] clauses = {
                "The Supplier shall supply the goods described in the purchase orders issued by the Buyer from time to time.",
                "The aggregate value of supplies under this Agreement shall not exceed " + FMT.money(m.getTotal()) + " (" + m.getAmountInWords() + ").",
                "Payment shall be made within thirty (30) days of receipt of a valid tax invoice, by NEFT/RTGS to " + m.getBank().getBankName()
                        + ", A/c " + m.getBank().getAccountNo() + ", IFSC " + m.getBank().getIfsc() + ".",
                "Goods and Services Tax shall be charged at the rate applicable on the date of supply.",
                "Either party may terminate this Agreement with thirty (30) days written notice.",
                "Disputes shall be subject to the jurisdiction of the courts at " + m.getIssuer().getCity() + "."};
        for (int i = 0; i < clauses.length; i++) para(doc, ParagraphAlignment.BOTH, (i + 1) + ". " + clauses[i], 10, false);
        XWPFTable sig = doc.createTable(1, 2);
        cell(sig, 0, 0, "For " + m.getIssuer().getName() + "\n\n\nAuthorised Signatory", false);
        cell(sig, 0, 1, "For " + m.getRecipient().getName() + "\n\n\nAuthorised Signatory", false);
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------------------------

    private static void para(XWPFDocument doc, ParagraphAlignment align, String text, int size, boolean bold) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(align);
        run(p, text, size, bold);
    }

    private static void cell(XWPFTable table, int row, int col, String text, boolean bold) {
        XWPFTableCell c = table.getRow(row).getCell(col);
        XWPFParagraph p = c.getParagraphs().get(0);
        run(p, text, 9, bold);
    }

    private static void run(XWPFParagraph p, String text, int size, boolean bold) {
        XWPFRun r = p.createRun();
        r.setFontFamily(FONT);
        r.setFontSize(size);
        r.setBold(bold);
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) r.addBreak();
            r.setText(lines[i]);
        }
    }
}
