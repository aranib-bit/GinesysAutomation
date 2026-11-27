package com.tests.config;

import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.testng.Assert.assertTrue;

/**
 * Keeps the {@code Jenkinsfile} and {@code pom.xml} in step (browser-free, DB-free, no Jenkins needed): every profile Jenkins may run exists in
 * the pom, every default a job name maps to is allowed, and a pom profile is either runnable from Jenkins or listed here as local-only, so a new
 * profile cannot be silently left out of Jenkins. Run with {@code -Dtest=JenkinsProfileSyncTest}.
 */
public class JenkinsProfileSyncTest {

    /** Pom profiles that are deliberately not run from Jenkins (smoke/verification/CPD/legacy aggregates). Adding to this list is a decision, not a default. */
    private static final Set<String> LOCAL_ONLY = Set.of(
            "accountclass-single", "ap-smoke", "apvoucher", "ar-ap-mandatory", "cpd", "general-voucher", "gridcolumnmenu-smoke",
            "gv-edit", "ledger-create", "mandatory", "regression", "regression-generalvoucher-edit-phase1", "regression-phase1", "regression-phase2",
            "regression-phase3", "smoke", "vendor-conditional", "verify-gv-p2-skips", "verify-site-fix");

    private static final Pattern QUOTED = Pattern.compile("'([^']+)'");

    private static String read(String file) throws IOException {
        return Files.readString(Path.of(file));
    }

    private static Set<String> jenkinsAllowed() throws IOException {
        Matcher m = Pattern.compile("def allowedProfiles\\(\\) \\{(.*?)\\n\\}", Pattern.DOTALL).matcher(read("Jenkinsfile"));
        assertTrue(m.find(), "allowedProfiles() not found in the Jenkinsfile");
        Set<String> ids = new TreeSet<>();
        for (String line : m.group(1).split("\\R")) {
            String code = line.contains("//") ? line.substring(0, line.indexOf("//")) : line;
            Matcher q = QUOTED.matcher(code);
            while (q.find()) ids.add(q.group(1));
        }
        return ids;
    }

    private static Set<String> pomProfiles() throws IOException {
        Matcher m = Pattern.compile("<profile>\\s*<id>([^<]+)</id>").matcher(read("pom.xml"));
        Set<String> ids = new TreeSet<>();
        while (m.find()) ids.add(m.group(1).trim());
        return ids;
    }

    @Test
    public void everyJenkinsProfileExistsInThePom() throws IOException {
        Set<String> missing = new TreeSet<>(jenkinsAllowed());
        missing.removeAll(pomProfiles());
        assertTrue(missing.isEmpty(), "allowedProfiles() lists profiles that pom.xml does not define: " + missing);
    }

    @Test
    public void everyPomProfileIsRunnableFromJenkinsOrExplicitlyLocalOnly() throws IOException {
        Set<String> unlisted = new TreeSet<>(pomProfiles());
        unlisted.removeAll(jenkinsAllowed());
        unlisted.removeAll(LOCAL_ONLY);
        assertTrue(unlisted.isEmpty(), "pom profiles neither in allowedProfiles() nor in LOCAL_ONLY (add to the Jenkinsfile, or record the local-only decision here): " + unlisted);
    }

    @Test
    public void everyDefaultProfileAJobNameMapsToIsAllowed() throws IOException {
        Matcher m = Pattern.compile("def pickDefaultProfile\\(jobName\\) \\{(.*?)\\n\\}", Pattern.DOTALL).matcher(read("Jenkinsfile"));
        assertTrue(m.find(), "pickDefaultProfile() not found in the Jenkinsfile");
        Set<String> allowed = jenkinsAllowed();
        Matcher ret = Pattern.compile("return '([^']+)'(?!\\s*\\+)").matcher(m.group(1));
        Set<String> notAllowed = new TreeSet<>();
        while (ret.find()) {
            if (!allowed.contains(ret.group(1))) notAllowed.add(ret.group(1));
        }
        // regression profiles are built as 'ar-regression-phase' + n in a loop, so only literal returns are checked here
        assertTrue(notAllowed.isEmpty(), "pickDefaultProfile() returns profiles that allowedProfiles() rejects: " + notAllowed);
    }
}
