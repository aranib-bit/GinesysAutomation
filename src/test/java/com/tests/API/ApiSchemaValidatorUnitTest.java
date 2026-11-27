package com.tests.API;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.gsl.api.validator.schema.ApiSchemaValidator;
import com.gsl.api.validator.schema.SchemaCallResult;
import com.gsl.api.validator.schema.SchemaCheck;
import com.gsl.validation.ApiValidationLevel;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.InputStream;
import java.util.List;

/** The AP API schemas applied to real captured payloads (run 20261113_173647) and to deliberately broken copies of them. */
public class ApiSchemaValidatorUnitTest {

    private static final ObjectMapper M = new ObjectMapper();
    private static final String CREATE_REQ = "POST_Finance_api_vouchers_ap.request";
    private static final String CREATE_RESP = "POST_Finance_api_vouchers_ap.response";

    private static ObjectNode sample(String name) throws Exception {
        try (InputStream in = ApiSchemaValidatorUnitTest.class.getClassLoader().getResourceAsStream("api-schemas/samples/" + name)) {
            return (ObjectNode) M.readTree(in);
        }
    }

    private static SchemaCallResult check(String key, String side, ObjectNode body, ApiValidationLevel level) {
        return ApiSchemaValidator.validate("#1 TEST", key, side, body.toString(), level);
    }

    private static List<SchemaCheck> failed(SchemaCallResult r) {
        return r.checks().stream().filter(SchemaCheck::failedAny).toList();
    }

    private static ObjectNode line(ObjectNode req) {
        return (ObjectNode) ((ArrayNode) req.get("apVoucherDetail")).get(0);
    }

    @Test
    public void keyIsBuiltFromMethodAndPathIgnoringHostAndQuery() {
        Assert.assertEquals(ApiSchemaValidator.keyOf("POST", "https://h.example/Finance/api/vouchers/ap", "Request"), CREATE_REQ);
        Assert.assertEquals(ApiSchemaValidator.keyOf("GET", "/Finance/api/sites?x=1", "Response"), "GET_Finance_api_sites.response");
    }

    @Test
    public void realCapturedPayloadsPassEveryRule() throws Exception {
        for (String s : new String[]{"ap_create_request_advance.json", "ap_create_request_document.json", "ap_create_request_tds.json"}) {
            SchemaCallResult r = check(CREATE_REQ, "Request", sample(s), ApiValidationLevel.BLOCKING);
            Assert.assertTrue(r.covered());
            Assert.assertTrue(failed(r).isEmpty(), s + " should pass but failed: " + failed(r));
            Assert.assertTrue(r.checks().size() > 40, "every verification is listed, passes included (" + r.checks().size() + ")");
        }
        SchemaCallResult resp = check(CREATE_RESP, "Response", sample("ap_create_response.json"), ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(resp).isEmpty(), String.valueOf(failed(resp)));
        SchemaCallResult schemes = check("GET_Finance_api_docnumberschemes.response", "Response", sample("docnumberschemes_response.json"), ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(schemes).isEmpty(), String.valueOf(failed(schemes)));
    }

    @Test
    public void wrongDataTypeIsReportedAsADataTypeFailureAtItsPath() throws Exception {
        ObjectNode req = sample("ap_create_request_advance.json");
        req.put("docSchemeCode", "214");   // string instead of integer
        SchemaCallResult r = check(CREATE_REQ, "Request", req, ApiValidationLevel.BLOCKING);
        SchemaCheck hit = failed(r).stream().filter(c -> c.path().equals("docSchemeCode")).findFirst().orElseThrow();
        Assert.assertEquals(hit.checkType(), "Data type");
        Assert.assertEquals(hit.status(), SchemaCheck.Status.FAIL);
    }

    @Test
    public void missingRequiredFieldIsReportedAsRequiredAtItsPath() throws Exception {
        ObjectNode resp = sample("ap_create_response.json");
        ((ObjectNode) resp.get("result")).remove("code");
        SchemaCallResult r = check(CREATE_RESP, "Response", resp, ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(r).stream().anyMatch(c -> c.path().equals("result.code") && c.checkType().equals("Required")), String.valueOf(failed(r)));
    }

    @Test
    public void advanceCarryingAdjustmentsBreaksTheOnAccountConditionalRule() throws Exception {
        ObjectNode adv = sample("ap_create_request_advance.json");
        ObjectNode doc = sample("ap_create_request_document.json");
        line(adv).set("apVoucherAdjustmentDetail", line(doc).get("apVoucherAdjustmentDetail"));
        SchemaCallResult r = check(CREATE_REQ, "Request", adv, ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(r).stream().anyMatch(c -> c.checkType().equals("Conditional") && c.expected().startsWith("On Account = true")),
                "got " + failed(r));
    }

    @Test
    public void documentPaymentWithoutAdjustmentsBreaksTheOnAccountFalseRule() throws Exception {
        ObjectNode doc = sample("ap_create_request_document.json");
        line(doc).putNull("apVoucherAdjustmentDetail");
        SchemaCallResult r = check(CREATE_REQ, "Request", doc, ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(r).stream().anyMatch(c -> c.checkType().equals("Conditional") && c.expected().startsWith("On Account = false")),
                "got " + failed(r));
    }

    @Test
    public void tdsLineMissingItsRateBreaksTheTdsConditionalRuleAndOnlyThatRule() throws Exception {
        ObjectNode tds = sample("ap_create_request_tds.json");
        line(tds).putNull("tdsRate");
        SchemaCallResult r = check(CREATE_REQ, "Request", tds, ApiValidationLevel.BLOCKING);
        List<SchemaCheck> f = failed(r);
        Assert.assertTrue(f.stream().anyMatch(c -> c.checkType().equals("Conditional") && c.expected().startsWith("Line deducts TDS")), "got " + f);
        Assert.assertFalse(f.stream().anyMatch(c -> c.checkType().equals("Conditional") && c.expected().startsWith("On Account")), "unrelated rule must stay green: " + f);
    }

    @Test
    public void observedValueSetFailureIsDetailSoItIsAWarningUnderStagedAndAFailureUnderBlocking() throws Exception {
        ObjectNode req = sample("ap_create_request_advance.json");
        req.put("documentStatus", "Z");   // an enum observed as {N}
        SchemaCheck blocking = failed(check(CREATE_REQ, "Request", req, ApiValidationLevel.BLOCKING)).stream()
                .filter(c -> c.path().equals("documentStatus")).findFirst().orElseThrow();
        Assert.assertEquals(blocking.status(), SchemaCheck.Status.FAIL);
        SchemaCheck staged = failed(check(CREATE_REQ, "Request", req, ApiValidationLevel.STAGED)).stream()
                .filter(c -> c.path().equals("documentStatus")).findFirst().orElseThrow();
        Assert.assertEquals(staged.status(), SchemaCheck.Status.WARN);
        SchemaCheck reportOnly = failed(check(CREATE_REQ, "Request", req, ApiValidationLevel.REPORT_ONLY)).stream()
                .filter(c -> c.path().equals("documentStatus")).findFirst().orElseThrow();
        Assert.assertEquals(reportOnly.status(), SchemaCheck.Status.WARN);
    }

    @Test
    public void coreFailureStillFailsUnderStagedButNotUnderReportOnly() throws Exception {
        ObjectNode resp = sample("ap_create_response.json");
        resp.put("success", "yes");   // boolean expected
        Assert.assertTrue(failed(check(CREATE_RESP, "Response", resp, ApiValidationLevel.STAGED)).stream().anyMatch(c -> c.status() == SchemaCheck.Status.FAIL));
        Assert.assertTrue(failed(check(CREATE_RESP, "Response", resp, ApiValidationLevel.REPORT_ONLY)).stream().noneMatch(c -> c.status() == SchemaCheck.Status.FAIL));
    }

    @Test
    public void aCallWithoutASchemaIsReportedNotCoveredAndABodyThatIsNotJsonFails() {
        SchemaCallResult none = ApiSchemaValidator.validate("#2 X", "GET_nothing_here.response", "Response", "{}", ApiValidationLevel.BLOCKING);
        Assert.assertFalse(none.covered());
        SchemaCallResult bad = ApiSchemaValidator.validate("#3 X", CREATE_RESP, "Response", "<html>502</html>", ApiValidationLevel.BLOCKING);
        Assert.assertTrue(bad.covered());
        Assert.assertEquals(bad.checks().get(0).status(), SchemaCheck.Status.FAIL);
    }

    /** The refusal body exactly as the live server sent it (run 20261117_130617, NEG_BLANK_CASHBANK): PascalCase keys, no success key. */
    private static final String REFUSAL_BODY = "{\"Status\":1,\"Timestamp\":\"2026-11-17T13:09:11.1497879+05:30\",\"Message\":\"System was unable to process your request due to an internal error!!\","
            + "\"Result\":null,\"DataVersion\":null,\"Error\":{\"Code\":\"system_error\",\"Message\":\"'cashBankGL' cannot be null.\",\"Target\":\"\",\"Detail\":null,"
            + "\"InnerError\":{\"ErrorCode\":null,\"UserMessage\":\"'cashBankGL' cannot be null.\"}}}";

    @Test
    public void refusedCallInARefusalScenarioShowsSpoiledRequestAsExpectedAndChecksTheRefusalEnvelope() throws Exception {
        ObjectNode spoiled = sample("ap_create_request_advance.json");
        spoiled.put("docSchemeCode", "oops");              // breaks a schema rule
        com.gsl.api.validator.schema.SchemaValidationLog.begin(true);
        try {
            com.gsl.api.validator.schema.SchemaValidationLog.onCall("#1 POST /Finance/api/vouchers/ap", "POST",
                    "https://h.example/Finance/api/vouchers/ap", spoiled.toString(), REFUSAL_BODY, 200);
            List<SchemaCallResult> rs = com.gsl.api.validator.schema.SchemaValidationLog.results();
            Assert.assertEquals(rs.size(), 2);
            SchemaCallResult req = rs.get(0), resp = rs.get(1);
            Assert.assertEquals(req.side(), "Request");
            Assert.assertTrue(req.count(SchemaCheck.Status.EXPECTED) > 0, "the spoil must show up as an expected difference");
            Assert.assertEquals(req.count(SchemaCheck.Status.FAIL), 0, "a spoiled request never fails the test");
            Assert.assertEquals(resp.side(), "Response (refusal)");
            Assert.assertTrue(resp.schemaFile().endsWith("response.refusal.schema.json"));
            Assert.assertEquals(resp.count(SchemaCheck.Status.FAIL), 0, String.valueOf(failed(resp)));
            Assert.assertTrue(com.gsl.api.validator.schema.SchemaValidationLog.blockingFailures().isEmpty());
        } finally {
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    @Test
    public void refusalSchemaRejectsAnAcceptedResponseAndAMalformedErrorEnvelope() throws Exception {
        SchemaCallResult accepted = ApiSchemaValidator.validate("#1 X", CREATE_RESP + ".refusal", "Response (refusal)",
                sample("ap_create_response.json").toString(), ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(accepted).stream().anyMatch(c -> c.path().equals("Status") || c.path().equals("Error")), "an accepted create is not a refusal: " + failed(accepted));
        ObjectNode noMessage = (ObjectNode) M.readTree(REFUSAL_BODY);
        ((ObjectNode) noMessage.get("Error")).remove("Message");
        SchemaCallResult bad = check(CREATE_RESP + ".refusal", "Response (refusal)", noMessage, ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(bad).stream().anyMatch(c -> c.path().equals("Error.Message") && c.checkType().equals("Required")), String.valueOf(failed(bad)));
    }

    @Test
    public void refusalModeLeavesOrdinaryCallsOnTheNormalSchemas() throws Exception {
        com.gsl.api.validator.schema.SchemaValidationLog.begin(true);
        try {
            com.gsl.api.validator.schema.SchemaValidationLog.onCall("#1 GET /Finance/api/docnumberschemes", "GET",
                    "/Finance/api/docnumberschemes", null, sample("docnumberschemes_response.json").toString(), 200);
            SchemaCallResult only = com.gsl.api.validator.schema.SchemaValidationLog.results().get(0);
            Assert.assertEquals(only.side(), "Response");
            Assert.assertEquals(only.count(SchemaCheck.Status.FAIL), 0);
        } finally {
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    @Test
    public void refusalIsRecognisedFromHttpErrorSuccessFalseOrTheLivePascalCaseEnvelope() {
        // HTTP 200 with the live PascalCase envelope (no success key) - the case the first live run missed
        Assert.assertTrue(com.gsl.api.validator.schema.SchemaValidationLog.isRefusalForTest(REFUSAL_BODY, 200));
        Assert.assertTrue(com.gsl.api.validator.schema.SchemaValidationLog.isRefusalForTest("{\"success\":false}", 200));
        Assert.assertTrue(com.gsl.api.validator.schema.SchemaValidationLog.isRefusalForTest("not json", 500));
        Assert.assertFalse(com.gsl.api.validator.schema.SchemaValidationLog.isRefusalForTest("{\"status\":0,\"success\":true,\"error\":null}", 200));
    }

    @Test
    public void failedLoginIsAnExpectedAnswerOfTheTokenEndpointInAnyTest() {
        com.gsl.api.validator.schema.SchemaValidationLog.begin();   // an ordinary (non-refusal) test
        try {
            String bad = "{\"error\":\"invalid_grant\",\"error_description\":\"000|The user name or password is incorrect.|\"}";
            com.gsl.api.validator.schema.SchemaValidationLog.onCall("#1 POST /WebAPI/token", "POST", "https://h.example/WebAPI/token", "(omitted)", bad, 400);
            String ok = "{\"accessToken\":\"***REDACTED***\"}";
            com.gsl.api.validator.schema.SchemaValidationLog.onCall("#2 POST /WebAPI/token", "POST", "https://h.example/WebAPI/token", "(omitted)", ok, 200);
            List<SchemaCallResult> rs = com.gsl.api.validator.schema.SchemaValidationLog.results();
            Assert.assertEquals(rs.get(0).side(), "Response (refusal)");
            Assert.assertEquals(rs.get(0).count(SchemaCheck.Status.FAIL), 0, String.valueOf(failed(rs.get(0))));
            Assert.assertEquals(rs.get(1).side(), "Response", "a 200 login is checked against the success schema");
        } finally {
            com.gsl.api.validator.schema.SchemaValidationLog.end();
        }
    }

    @Test
    public void generalVoucherLedgerFlagsAreCheckedAgainstTheirDisplayText() throws Exception {
        String key = "GET_Finance_api_ledgers.response";
        ObjectNode ok = sample("gv_ledgers_response.json");
        SchemaCallResult good = check(key, "Response", ok, ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(good).isEmpty(), String.valueOf(failed(good)));
        Assert.assertTrue(good.checks().stream().anyMatch(c -> c.checkType().equals("Conditional") && c.expected().startsWith("Sub-ledger applicability")));

        ObjectNode bad = sample("gv_ledgers_response.json");
        ObjectNode first = (ObjectNode) bad.get("result").get("items").get(0);
        first.put("subLedgerApplicable", "Y");
        first.put("subLedgerApplicableDisplay", "No");      // flag says Y, display says No
        SchemaCallResult r = check(key, "Response", bad, ApiValidationLevel.BLOCKING);
        Assert.assertTrue(failed(r).stream().anyMatch(c -> c.checkType().equals("Conditional") && c.expected().startsWith("Sub-ledger applicability")), "got " + failed(r));

        ObjectNode unknown = sample("gv_ledgers_response.json");
        ((ObjectNode) unknown.get("result").get("items").get(0)).put("siteApplicable", "X");
        Assert.assertTrue(failed(check(key, "Response", unknown, ApiValidationLevel.BLOCKING)).stream().anyMatch(c -> c.path().equals("result.items[].siteApplicable")));
    }
}
