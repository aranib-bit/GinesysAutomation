package com.tests.API;

import com.gsl.enums.AppFeature;
import com.gsl.enums.AppOperation;
import com.gsl.enums.ListCheck;
import com.gsl.enums.TestScope;
import com.gsl.execution.config.TestExecutionConfig;
import com.gsl.execution.config.TestExecutionConfigFactory;
import com.gsl.execution.metadata.TestMethodMetadata;
import com.gsl.execution.reporting.ExecutionManifestWriter;
import com.gsl.execution.selection.TestExclusionReason;
import com.gsl.execution.selection.TestSelectionEngine;
import com.gsl.execution.selection.TestSelectionResult;
import com.gsl.pages.enums.topmenucomponent.MainModuleType;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The selection contract: OR within a dimension, AND across, unannotated rules, validation, manifest status. */
public class TestSelectionEngineUnitTest {

    private static final TestSelectionEngine ENGINE = new TestSelectionEngine(
            (module, sub) -> {
                if (sub.equals("FinanceAPVoucher")) return "Vouchers";
                throw new IllegalArgumentException("unknown " + sub);
            });

    private static TestExecutionConfig cfg(String... kv) {
        Map<String, String> p = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) p.put(kv[i], kv[i + 1]);
        return TestExecutionConfigFactory.from(p::get);
    }

    private static TestMethodMetadata m(String name, Set<AppOperation> ops, Set<AppFeature> f, Set<TestScope> s, Set<ListCheck> c) {
        return new TestMethodMetadata(name, true, MainModuleType.FINANCE, "FinanceAPVoucher", ops, f, s, c);
    }

    private static final TestMethodMetadata AP_ADD_SANITY =
            m("addSanity", Set.of(AppOperation.ADD), Set.of(), Set.of(TestScope.MANDATORY, TestScope.SANITY), Set.of());
    private static final TestMethodMetadata AP_EDIT =
            m("edit", Set.of(AppOperation.MODIFY), Set.of(), Set.of(TestScope.MANDATORY), Set.of());
    private static final TestMethodMetadata LIST_PAGING =
            m("paging", Set.of(), Set.of(AppFeature.LIST_VIEW), Set.of(TestScope.REGRESSION), Set.of(ListCheck.PAGING));
    private static final TestMethodMetadata UNANNOTATED = TestMethodMetadata.unannotated("plain");

    private static boolean sel(TestExecutionConfig c, TestMethodMetadata md) {
        return ENGINE.evaluate(c, md).selected();
    }

    @Test
    public void noFilterSelectsEverythingIncludingUnannotated() {
        TestExecutionConfig c = cfg();
        Assert.assertTrue(c.isUnfiltered());
        Assert.assertTrue(sel(c, AP_ADD_SANITY) && sel(c, UNANNOTATED) && sel(c, LIST_PAGING));
    }

    @Test
    public void allMeansNoRestriction() {
        Assert.assertTrue(cfg("fw.operation", "ALL", "fw.feature", "all").isUnfiltered());
    }

    @Test
    public void operationFilterUsesOrWithinTheDimension() {
        TestExecutionConfig c = cfg("fw.operation", "ADD,MODIFY");
        Assert.assertTrue(sel(c, AP_ADD_SANITY) && sel(c, AP_EDIT));
        Assert.assertFalse(sel(c, LIST_PAGING));
        Assert.assertEquals(ENGINE.evaluate(c, LIST_PAGING).reason(), TestExclusionReason.OPERATION_MISMATCH);
    }

    @Test
    public void featureAndScopeRequireExplicitMetadata() {
        Assert.assertTrue(sel(cfg("fw.feature", "LIST_VIEW"), LIST_PAGING));
        Assert.assertFalse(sel(cfg("fw.feature", "LIST_VIEW"), AP_ADD_SANITY));
        Assert.assertTrue(sel(cfg("fw.scope", "SANITY"), AP_ADD_SANITY));
        Assert.assertFalse(sel(cfg("fw.scope", "SANITY"), AP_EDIT));
    }

    @Test
    public void scopesAreIndependentAndNeverInferred() {
        Assert.assertFalse(sel(cfg("fw.scope", "SANITY"), AP_EDIT), "MANDATORY must not imply SANITY");
        Assert.assertFalse(sel(cfg("fw.scope", "REGRESSION"), AP_ADD_SANITY));
    }

    @Test
    public void dimensionsComposeWithAnd() {
        TestExecutionConfig c = cfg("fw.operation", "ADD", "fw.scope", "SANITY");
        Assert.assertTrue(sel(c, AP_ADD_SANITY));
        Assert.assertFalse(sel(c, AP_EDIT));
        Assert.assertFalse(sel(cfg("fw.operation", "ADD", "fw.feature", "LIST_VIEW"), LIST_PAGING));
    }

    @Test
    public void listCheckSelectsOnlyThatCheck() {
        TestMethodMetadata ordering = m("order", Set.of(), Set.of(AppFeature.LIST_VIEW), Set.of(), Set.of(ListCheck.ORDER_BY));
        TestExecutionConfig c = cfg("fw.feature", "LIST_VIEW", "fw.listCheck", "PAGING");
        Assert.assertTrue(sel(c, LIST_PAGING));
        Assert.assertFalse(sel(c, ordering));
    }

    @Test
    public void unannotatedRunsUnderLegacyFiltersButNotUnderAttributeFilters() {
        Assert.assertTrue(sel(cfg("fw.module", "FINANCE"), UNANNOTATED));
        Assert.assertFalse(sel(cfg("fw.operation", "ADD"), UNANNOTATED));
        Assert.assertEquals(ENGINE.evaluate(cfg("fw.scope", "SANITY"), UNANNOTATED).reason(), TestExclusionReason.UNANNOTATED);
        Assert.assertTrue(sel(cfg("fw.operation", "ADD", "fw.unannotated", "include"), UNANNOTATED));
    }

    @Test
    public void legacyModuleSubModuleAndGroupFiltersStillWork() {
        Assert.assertTrue(sel(cfg("fw.module", "FINANCE", "fw.subModule", "FinanceAPVoucher", "fw.group", "Vouchers"), AP_ADD_SANITY));
        Assert.assertEquals(ENGINE.evaluate(cfg("fw.module", "INVENTORY"), AP_ADD_SANITY).reason(), TestExclusionReason.MODULE_MISMATCH);
        Assert.assertEquals(ENGINE.evaluate(cfg("fw.subModule", "FinanceARVoucher"), AP_ADD_SANITY).reason(), TestExclusionReason.SUBMODULE_MISMATCH);
        Assert.assertEquals(ENGINE.evaluate(cfg("fw.group", "Other"), AP_ADD_SANITY).reason(), TestExclusionReason.GROUP_MISMATCH);
        TestMethodMetadata unresolvable = new TestMethodMetadata("x", true, MainModuleType.FINANCE, "Nope",
                Set.of(), Set.of(), Set.of(), Set.of());
        Assert.assertEquals(ENGINE.evaluate(cfg("fw.group", "Vouchers"), unresolvable).reason(), TestExclusionReason.GROUP_UNRESOLVABLE);
    }

    @Test
    public void invalidValuesAreRejectedWithTheAllowedList() {
        for (String[] bad : new String[][]{{"fw.operation", "CREATE"}, {"fw.operation", "NONE"}, {"fw.feature", "SANITY"},
                {"fw.scope", "APPROVAL"}, {"fw.listCheck", "X"}, {"fw.selection.dryRun", "maybe"}, {"fw.unannotated", "x"}}) {
            try {
                cfg(bad);
                Assert.fail("expected rejection of " + String.join("=", bad));
            } catch (IllegalArgumentException e) {
                Assert.assertTrue(e.getMessage().contains(bad[0]), e.getMessage());
            }
        }
    }

    @Test
    public void sanityIsAScopeNotAFeature() {
        try {
            cfg("fw.feature", "SANITY");
            Assert.fail();
        } catch (IllegalArgumentException expected) {
            Assert.assertTrue(expected.getMessage().contains("LIST_VIEW"));
        }
    }

    @Test
    public void resultCountsAndManifestStatus() {
        TestExecutionConfig c = cfg("fw.operation", "ADD");
        TestSelectionResult r = TestSelectionResult.evaluate("T1", c, List.of(AP_ADD_SANITY, AP_EDIT, LIST_PAGING, UNANNOTATED), ENGINE);
        Assert.assertEquals(r.total(), 4);
        Assert.assertEquals(r.selected(), List.of("addSanity"));
        Assert.assertEquals(r.excludedByReason().get(TestExclusionReason.OPERATION_MISMATCH).intValue(), 2);
        Assert.assertEquals(r.excludedByReason().get(TestExclusionReason.UNANNOTATED).intValue(), 1);
        Assert.assertEquals(ExecutionManifestWriter.status(c, r), "SELECTED");
        Assert.assertTrue(ExecutionManifestWriter.toJson(c, r).contains("\"status\": \"SELECTED\""));

        TestSelectionResult none = TestSelectionResult.evaluate("T2", cfg("fw.operation", "DELETE"), List.of(AP_EDIT), ENGINE);
        Assert.assertEquals(ExecutionManifestWriter.status(cfg("fw.operation", "DELETE"), none), "NO_TESTS_SELECTED");
        Assert.assertEquals(ExecutionManifestWriter.status(cfg("fw.selection.dryRun", "true"), none), "DRY_RUN");
    }
}
