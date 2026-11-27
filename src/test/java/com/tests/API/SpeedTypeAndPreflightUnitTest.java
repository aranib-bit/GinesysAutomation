package com.tests.API;

import com.gsl.enums.ApiPlatform;
import com.gsl.enums.ExecutionSpeed;
import com.gsl.enums.TestType;
import com.gsl.execution.config.TestExecutionConfig;
import com.gsl.execution.config.TestExecutionConfigFactory;
import com.gsl.execution.metadata.TestMethodMetadata;
import com.gsl.execution.selection.TestExclusionReason;
import com.gsl.execution.selection.TestSelectionEngine;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import com.gsl.testdata.ExecutionSet;
import com.gsl.testdata.LoginType;
import com.gsl.testdata.UserCredential;
import com.gsl.testdata.UserType;
import com.gsl.testdata.UsersListPreflight;
import com.gsl.utils.dataprovider.fixture.finance.ApVoucherFastSet;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Step 0 and Step 1/1b of the AP Voucher API-first plan: password redaction, the user-list preflight, and the
 * type / API-platform / speed selection rules. Uses synthetic credentials only.
 */
public class SpeedTypeAndPreflightUnitTest {

    private static final TestSelectionEngine ENGINE = new TestSelectionEngine((module, sub) -> "Vouchers");

    private static TestExecutionConfig cfg(String... kv) {
        Map<String, String> p = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) p.put(kv[i], kv[i + 1]);
        return TestExecutionConfigFactory.from(p::get);
    }

    private static TestMethodMetadata method(TestType type, ApiPlatform platform, Set<ExecutionSpeed> speeds) {
        return new TestMethodMetadata("m", true, MainModuleType.FINANCE, "FinanceAPVoucher",
                Set.of(), Set.of(), Set.of(), Set.of(), type, platform, speeds);
    }

    private static boolean sel(TestExecutionConfig c, TestMethodMetadata m) {
        return ENGINE.evaluate(c, m).selected();
    }

    private static UserCredential user(String name, String password, LoginType login) {
        return new UserCredential(name, password, Set.of(UserType.UI), login, ExecutionSet.SET1, null);
    }

    // ─── Step 0: redaction ──────────────────────────────────────────────────

    @Test
    public void userCredentialToStringNeverContainsThePassword() {
        UserCredential u = user("tester1", "S3cr3t-Value!", LoginType.ERP);
        String text = u.toString() + " | " + String.valueOf(u) + " | " + ("" + u);
        Assert.assertFalse(text.contains("S3cr3t-Value!"), "password leaked: " + text);
        Assert.assertTrue(text.contains("tester1") && text.contains("<redacted>"));
    }

    // ─── Step 0: preflight ──────────────────────────────────────────────────

    @Test
    public void preflightIsCleanForDistinctUsersWithPasswords() {
        Assert.assertTrue(UsersListPreflight.check(List.of(
                user("a", "pw", LoginType.ERP), user("b", "pw", LoginType.ERP))).isEmpty());
    }

    @Test
    public void sameUsernameMayRepeatAcrossLoginTypesButNotWithinOne() {
        Assert.assertTrue(UsersListPreflight.check(List.of(
                user("a", "pw", LoginType.ERP), user("a", "pw", LoginType.SSO))).isEmpty());
        List<UsersListPreflight.Problem> dup = UsersListPreflight.check(List.of(
                user("a", "pw", LoginType.ERP), user("A", "pw", LoginType.ERP)));
        Assert.assertEquals(dup.size(), 1);
        Assert.assertTrue(dup.get(0).message().contains("2 times"));
    }

    @Test
    public void blankPasswordIsAnErrorAndTheMessageNamesTheUserButNotAnyPassword() {
        List<UsersListPreflight.Problem> p = UsersListPreflight.check(List.of(user("nopw", "", LoginType.ERP)));
        Assert.assertEquals(p.size(), 1);
        Assert.assertEquals(p.get(0).severity(), UsersListPreflight.Severity.ERROR);
        Assert.assertTrue(p.get(0).message().contains("nopw"));
    }

    @Test
    public void failModeThrowsWarnModeContinues() {
        List<UsersListPreflight.Problem> p = UsersListPreflight.check(List.of(user("nopw", "", LoginType.ERP)));
        Assert.assertThrows(IllegalStateException.class, () -> UsersListPreflight.enforce(p, "fail"));
        UsersListPreflight.enforce(p, "warn");   // must not throw
    }

    @Test
    public void legacySecretColumnIsAWarningNotAnError() {
        List<UsersListPreflight.Problem> p = UsersListPreflight.checkHeaders("APIUsers", Set.of("apikey", "usage"));
        Assert.assertEquals(p.size(), 1);
        Assert.assertEquals(p.get(0).severity(), UsersListPreflight.Severity.WARNING);
        UsersListPreflight.enforce(p, "fail");   // warnings never stop the suite
    }

    // ─── Step 1b: speed parsing ─────────────────────────────────────────────

    @Test
    public void speedUnsetMeansNoFilterAndThePropertyIsCaseInsensitive() {
        Assert.assertNull(ExecutionSpeed.parse(null));
        Assert.assertNull(ExecutionSpeed.parse("  "));
        Assert.assertEquals(ExecutionSpeed.parse("fast"), ExecutionSpeed.FAST);
        Assert.assertEquals(ExecutionSpeed.parse(" Slow "), ExecutionSpeed.SLOW);
        Assert.assertThrows(IllegalArgumentException.class, () -> ExecutionSpeed.parse("medium"));
        Assert.assertTrue(cfg().isUnfiltered(), "no option must leave the run unfiltered, exactly as before");
        Assert.assertFalse(cfg("exec.speed", "FAST").isUnfiltered());
    }

    // ─── Step 1b: engine rules ──────────────────────────────────────────────

    @Test
    public void slowIsUiOnlyAndFastKeepsApiPlusUi() {
        TestMethodMetadata ui = method(TestType.WEB, ApiPlatform.WEBAPI, Set.of());
        TestMethodMetadata api = method(TestType.API, ApiPlatform.WEBAPI, Set.of());
        Assert.assertTrue(sel(cfg("exec.speed", "SLOW"), ui));
        Assert.assertFalse(sel(cfg("exec.speed", "SLOW"), api));
        Assert.assertEquals(ENGINE.evaluate(cfg("exec.speed", "SLOW"), api).reason(), TestExclusionReason.SPEED_MISMATCH);
        Assert.assertTrue(sel(cfg("exec.speed", "FAST"), ui) && sel(cfg("exec.speed", "FAST"), api));
    }

    @Test
    public void explicitSlowOnlyUiMethodIsLeftOutOfFast() {
        TestMethodMetadata slowOnly = method(TestType.WEB, ApiPlatform.WEBAPI, Set.of(ExecutionSpeed.SLOW));
        Assert.assertTrue(sel(cfg("exec.speed", "SLOW"), slowOnly));
        Assert.assertFalse(sel(cfg("exec.speed", "FAST"), slowOnly));
        Assert.assertTrue(sel(cfg(), slowOnly), "with no speed set every method is selected as before");
    }

    @Test
    public void unannotatedMethodsAreNeverExcludedBySpeed() {
        TestMethodMetadata plain = TestMethodMetadata.unannotated("plain");
        Assert.assertTrue(sel(cfg("exec.speed", "SLOW"), plain));
        Assert.assertTrue(sel(cfg("exec.speed", "FAST"), plain));
    }

    @Test
    public void anApiTestNobodyAskedForIsLeftOutSoExistingRunsAreUnchanged() {
        TestMethodMetadata api = method(TestType.API, ApiPlatform.WEBAPI, Set.of());
        TestMethodMetadata ui = method(TestType.WEB, ApiPlatform.WEBAPI, Set.of());
        // No speed and no type: the API test is excluded, the UI test and unannotated methods are untouched.
        Assert.assertFalse(sel(cfg(), api));
        Assert.assertEquals(ENGINE.evaluate(cfg(), api).reason(), TestExclusionReason.API_NOT_REQUESTED);
        Assert.assertTrue(sel(cfg(), ui) && sel(cfg(), TestMethodMetadata.unannotated("plain")));
        // Other filters do not request it either.
        Assert.assertFalse(sel(cfg("fw.module", "FINANCE"), api));
        // Asked for by speed FAST, or by listing API in fw.type.
        Assert.assertTrue(sel(cfg("exec.speed", "FAST"), api));
        Assert.assertTrue(sel(cfg("fw.type", "API"), api));
        Assert.assertTrue(sel(cfg("fw.type", "API,WEB"), api) && sel(cfg("fw.type", "API,WEB"), ui));
    }

    // ─── Step 1: type and platform ──────────────────────────────────────────

    @Test
    public void typeFilterAcceptsListsAndAllMeansNoRestriction() {
        TestMethodMetadata ui = method(TestType.WEB, ApiPlatform.WEBAPI, Set.of());
        TestMethodMetadata api = method(TestType.API, ApiPlatform.WEBAPI, Set.of());
        TestMethodMetadata mobile = method(TestType.MOBILE, ApiPlatform.WEBAPI, Set.of());
        TestExecutionConfig both = cfg("fw.type", "API,WEB");
        Assert.assertTrue(sel(both, ui) && sel(both, api));
        Assert.assertFalse(sel(both, mobile));
        Assert.assertEquals(ENGINE.evaluate(both, mobile).reason(), TestExclusionReason.TYPE_MISMATCH);
        Assert.assertTrue(cfg("fw.type", "ALL").isUnfiltered());
        Assert.assertThrows(IllegalArgumentException.class, () -> cfg("fw.type", "DESKTOP"));
    }

    @Test
    public void apiPlatformFilterOnlyAppliesToApiMethods() {
        TestMethodMetadata webApi = method(TestType.API, ApiPlatform.WEBAPI, Set.of());
        TestMethodMetadata publicApi = method(TestType.API, ApiPlatform.PUBLICAPI, Set.of());
        TestMethodMetadata ui = method(TestType.WEB, ApiPlatform.WEBAPI, Set.of());
        TestExecutionConfig onlyPublic = cfg("fw.apiPlatform", "PUBLICAPI");
        Assert.assertTrue(sel(onlyPublic, publicApi));
        Assert.assertFalse(sel(onlyPublic, webApi));
        Assert.assertEquals(ENGINE.evaluate(onlyPublic, webApi).reason(), TestExclusionReason.PLATFORM_MISMATCH);
        Assert.assertTrue(sel(onlyPublic, ui), "a UI method is not an API method, so the platform filter does not apply");
        Assert.assertThrows(IllegalArgumentException.class, () -> cfg("fw.apiPlatform", "K6BULK"));
    }

    // ─── Step 1b: the AP FAST row set ───────────────────────────────────────

    @Test
    public void fastSetHoldsOneMandatoryRowPerFlowAndNothingElse() {
        for (String id : List.of("DB_ADV_NO_TDS_MAND", "DB_ADV_TDS_MAND", "DB_AP_FIFO_BANK_SYSTEM",
                "DB_AP_REF_FIFO_BANK_SYSTEM", "DB_DOC_PARTIAL_UPDATE_PAYMENT_SELECT_DOC", "DB_AP_SD_MAND_SUPPLIER_SYSTEM")) {
            Assert.assertTrue(ApVoucherFastSet.isFast(id), id + " should be in the FAST set");
        }
        for (String id : List.of("DB_AP_SD_MAND_BANK_RANDOM_SUPPLIER",   // mandatory, but not a baseline
                "DB_AP_SD_MAND_SUPPLIER_USER",                           // regression tier
                "DB_ADV_TDS_PE_REG1", "DB_AP_FIFO_CASH", "DB_AP_NO_ADJ_CASH", "DB_NEG_BLANK_CASHBANK")) {
            Assert.assertFalse(ApVoucherFastSet.isFast(id), id + " must stay out of the FAST set");
        }
        Assert.assertFalse(ApVoucherFastSet.isFast(null));
    }
}
