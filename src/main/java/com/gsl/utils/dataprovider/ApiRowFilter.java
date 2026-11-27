package com.gsl.utils.dataprovider;

import com.gsl.config.ConfigFactory;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Re-run filter for the data-driven API twins: {@code -Dapi.rows=createArVoucherViaApi:9,createArVoucherViaApi:17} keeps only those rows, so a failed
 * row can be repeated without running the whole phase. Rows are identified by test method and the row's {@code invocationIndex} (stable for a given
 * workbook, unlike the per-run test-case id suffix). Empty = no filter.
 */
public final class ApiRowFilter {

    private ApiRowFilter() {}

    /** True when {@code api.rows} is empty or lists {@code method:invocationIndex}. */
    public static boolean selected(String method, int invocationIndex) {
        return selected(parse(ConfigFactory.getConfig().apiRows()), method, invocationIndex);
    }

    /** Pure rule, unit-tested. */
    public static boolean selected(Set<String> wanted, String method, int invocationIndex) {
        return wanted.isEmpty() || wanted.contains(key(method, invocationIndex));
    }

    public static Set<String> parse(String csv) {
        Set<String> out = new HashSet<>();
        if (csv == null) return out;
        for (String part : csv.split(",")) {
            String t = part.trim();
            if (!t.isEmpty()) out.add(t.toLowerCase(Locale.ROOT));
        }
        return out;
    }

    private static String key(String method, int invocationIndex) {
        return (method + ":" + invocationIndex).toLowerCase(Locale.ROOT);
    }
}
