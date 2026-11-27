package com.gsl.listeners;

import com.gsl.config.ConfigFactory;
import com.gsl.testdata.UserPool;
import com.gsl.testdata.UserType;
import com.gsl.utils.Log;
import org.testng.IAlterSuiteListener;
import org.testng.xml.XmlSuite;

import java.util.List;

/**
 * Sets how many rows of the WebAPI twin suites run at once from {@code api.parallel.threads} (default 4), clamped so the pool cannot be starved: a
 * running API test holds one WEBAPI login and its data gathering can briefly hold a second, so at most half the WEBAPI users the pool has (and at least
 * one) run together. Registered in the API suites' {@code <listeners>}; other suites keep their own thread counts.
 */
public class ApiParallelismListener implements IAlterSuiteListener {

    @Override
    public void alter(List<XmlSuite> suites) {
        int threads = threads();
        for (XmlSuite suite : suites) {
            suite.setDataProviderThreadCount(threads);
            Log.info("[ApiParallelism] suite '{}': data-provider-thread-count={} (api.parallel.threads clamped to the WEBAPI pool)", suite.getName(), threads);
        }
    }

    /** Requested threads, clamped to half the configured WEBAPI users (all of them when the workbook has no WEBAPI users: legacy UI-user fallback). */
    static int threads() {
        return clamp(ConfigFactory.getConfig().apiParallelThreads(), UserPool.allUsernamesOfType(UserType.WEBAPI).size());
    }

    /** Pure rule, unit-tested: {@code min(requested, webapiUsers / 2)}, at least 1; no clamp when there are no WEBAPI users. */
    public static int clamp(int requested, int webapiUsers) {
        int wanted = Math.max(1, requested);
        if (webapiUsers <= 0) return wanted;
        return Math.max(1, Math.min(wanted, webapiUsers / 2));
    }
}
