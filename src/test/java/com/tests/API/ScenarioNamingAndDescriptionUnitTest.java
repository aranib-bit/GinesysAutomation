package com.tests.API;

import com.gsl.reports.TestDataNode;
import com.gsl.reports.TestDataTreeRenderer;
import com.gsl.reports.master.SubLedgerDomainReporter;
import com.gsl.reports.master.SubLedgerTestDataTreeBuilder;
import com.gsl.testdata.dto.MergedProcurementVendorData;
import com.gsl.utils.dataprovider.fixture.master.SubLedgerLiveDbRefs;
import com.gsl.utils.dataprovider.fixture.master.VendorFixtureFactory;
import com.gsl.utils.dataprovider.fixture.master.VendorScenarioType;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Offline guard test enforcing {@code SCENARIO_NAMING_AND_COVERAGE_GUIDE.md} and
 * {@code TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md} on Vendor scenarios and reporting.
 */
public class ScenarioNamingAndDescriptionUnitTest {

    private static final Pattern CANONICAL_GRAMMAR = Pattern.compile(
            "^(POSITIVE|NEGATIVE|BOUNDARY|INLINE|PERMISSION)_(UI_AND_BUSINESS_MANDATORY|UI_MANDATORY|BUSINESS_MANDATORY|TAB_FULL_[A-Z]+|ALL_FIELDS)(_[A-Z0-9_]+)?$");

    @Test
    public void allVendorScenarioConstantsFollowCanonicalGrammarAndHaveDescriptions() {
        for (VendorScenarioType s : VendorScenarioType.values()) {
            String name = s.name();
            Assert.assertFalse(name.startsWith("POS_"), "POS_ prefix is forbidden (Stores POS collision): " + name);
            Assert.assertFalse(name.startsWith("NEG_"), "NEG_ abbreviation is forbidden: " + name);
            Assert.assertFalse(name.startsWith("BOUND_"), "BOUND_ abbreviation is forbidden: " + name);
            Assert.assertTrue(CANONICAL_GRAMMAR.matcher(name).matches(),
                    "Scenario constant does not match <KIND>_<COVERAGE>[_<SUBJECT>]: " + name);
            Assert.assertNotNull(s.kind());
            Assert.assertNotNull(s.coverage());
            Assert.assertFalse(s.tabs().isEmpty(), "Tabs must be declared for " + name);
            Assert.assertNotNull(s.description());
            Assert.assertTrue(s.description().startsWith("Verify that "),
                    "Description must start with 'Verify that ': " + name + " -> " + s.description());
        }
    }

    @Test
    public void domainReporterBuildsEarlySentenceAndRichTokensFromPlaceholder() {
        MergedProcurementVendorData placeholder = VendorFixtureFactory.placeholder(VendorScenarioType.POSITIVE_ALL_FIELDS);
        SubLedgerDomainReporter reporter = new SubLedgerDomainReporter();

        String sentence = reporter.buildSentence(placeholder);
        String richName = reporter.buildRichName(placeholder);

        Assert.assertNotNull(sentence);
        Assert.assertTrue(sentence.startsWith("Verify that "));
        Assert.assertTrue(sentence.contains("all active tab fields"));

        Assert.assertNotNull(richName);
        Assert.assertTrue(richName.contains("Kind:POSITIVE"));
        Assert.assertTrue(richName.contains("Cov:ALL_FIELDS"));
        Assert.assertTrue(richName.contains("Tabs:"));
    }

    @Test
    public void testDataTreeBuilderAndRendererProduceFoldableHtmlWithSources() {
        SubLedgerLiveDbRefs refs = SubLedgerLiveDbRefs.builder().build();
        MergedProcurementVendorData data = VendorScenarioType.POSITIVE_ALL_FIELDS.loadData(refs);

        List<TestDataNode> nodes = SubLedgerTestDataTreeBuilder.build(data, "PRC-VENDOR-ADD-POS", "DB");
        Assert.assertFalse(nodes.isEmpty());

        String html = TestDataTreeRenderer.renderHtml("Test Data — PRC-VENDOR-ADD-POS", nodes);
        Assert.assertTrue(html.contains("Identity"));
        Assert.assertTrue(html.contains("Procurement"));
        Assert.assertTrue(html.contains("Sales"));
        Assert.assertTrue(html.contains("Production"));
        Assert.assertTrue(html.contains("Finance"));
        Assert.assertTrue(html.contains("<th>Source</th>") || html.contains(">Source</th>"));
        Assert.assertFalse(html.contains(">null<"), "Null values must never be rendered");
    }
}
