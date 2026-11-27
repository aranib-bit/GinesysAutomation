package com.tests.storage;

import com.gsl.infrastructure.storage.attachment.AttachmentMetadata;
import com.gsl.infrastructure.storage.attachment.ErpAttachmentApi;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/** Parsing of the ERP API shapes used when the DB is off (samples trimmed from a browser capture, 2026-11-28; no secrets). */
public class ErpAttachmentApiUnitTest {

    private static final String LIST = "{\"status\":0,\"result\":{\"totalCount\":79,\"totalItem\":2,\"items\":["
            + "{\"code\":1190831,\"voucherNumber\":\"AP/00080614/26-27\"},{\"code\":1190800,\"voucherNumber\":\"AP/00080613/26-27\"}]},\"success\":true}";

    private static final String ROOTVIEW = "{\"result\":{\"code\":1190831,\"docNumber\":\"AP/00080614/26-27\",\"attachment\":{\"docCode\":1190831,"
            + "\"folderName\":null,\"files\":[{\"code\":182,\"fileName\":\"VMP/1190831/1795806810/Multi-tenant migration planning Phase 2.xlsx\","
            + "\"fileSize\":983856,\"fileType\":\".xlsx\",\"status\":\"E\"},{\"code\":183,\"fileName\":\"VMP/1190831/1795806810/MultiTenantCustomerLogin_1.xlsx\","
            + "\"fileSize\":54638,\"fileType\":\".xlsx\",\"status\":\"E\"}]}}}";

    private static final String LICENSE = "{\"status\":0,\"result\":{\"serialNumber\":\"RND\",\"enterpriseId\":\"01KZDY6JKV2RN8DF37M89Y43MQ\","
            + "\"instanceId\":\"01KZE2V00GNV8AJJ2G53ZZY29C\",\"companyName\":\"Hena Embroidery\"},\"success\":true}";

    @Test
    public void voucherCodeIsFoundByNumberFromTheListItems() {
        Assert.assertEquals(ErpAttachmentApi.parseVoucherCode(LIST, "AP/00080614/26-27"), Long.valueOf(1190831));
        Assert.assertEquals(ErpAttachmentApi.parseVoucherCode(LIST, "ap/00080613/26-27"), Long.valueOf(1190800), "number match ignores case");
        Assert.assertNull(ErpAttachmentApi.parseVoucherCode(LIST, "AP/99999999/26-27"));
    }

    @Test
    public void rootviewAttachmentsBecomeErpMetadataWithTheStoredKeyTail() {
        List<AttachmentMetadata> rows = ErpAttachmentApi.parseAttachments(ROOTVIEW, 1190831);
        Assert.assertEquals(rows.size(), 2);
        AttachmentMetadata m = rows.get(0);
        Assert.assertEquals(m.getStoredObjectKey(), "VMP/1190831/1795806810/Multi-tenant migration planning Phase 2.xlsx");
        Assert.assertEquals(m.getAttachmentId(), "182");
        Assert.assertEquals(m.getEntryType(), "VMP");
        Assert.assertEquals(m.getEntryCode(), "1190831");
        Assert.assertEquals(m.getTimestamp(), "1795806810");
        Assert.assertEquals(m.getFileName(), "Multi-tenant migration planning Phase 2.xlsx");
        Assert.assertEquals(m.getFileSize(), Long.valueOf(983856));
    }

    @Test
    public void aVoucherWithoutAttachmentsGivesNoRows() {
        Assert.assertTrue(ErpAttachmentApi.parseAttachments("{\"result\":{\"attachment\":{\"docCode\":1,\"files\":[]}}}", 1).isEmpty());
        Assert.assertTrue(ErpAttachmentApi.parseAttachments("{\"result\":{}}", 1).isEmpty());
    }

    @Test
    public void tenantIdsComeFromTheLicenseDetail() {
        String[] ids = ErpAttachmentApi.parseTenantIds(LICENSE);
        Assert.assertEquals(ids[0], "01KZDY6JKV2RN8DF37M89Y43MQ");
        Assert.assertEquals(ids[1], "01KZE2V00GNV8AJJ2G53ZZY29C");
        String[] none = ErpAttachmentApi.parseTenantIds("{\"result\":{}}");
        Assert.assertNull(none[0]);
    }

    @Test
    public void documentTypesMapToTheListSegments() {
        Assert.assertEquals(ErpAttachmentApi.segmentFor("AP_VOUCHER"), "apvouchers");
        Assert.assertEquals(ErpAttachmentApi.segmentFor("AR_VOUCHER"), "arvouchers");
        Assert.assertEquals(ErpAttachmentApi.segmentFor("GV_VOUCHER"), "generalvouchers");
        Assert.assertNull(ErpAttachmentApi.segmentFor("PO_VOUCHER"));
    }
}
