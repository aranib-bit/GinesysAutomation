package com.tests.API;

import com.gsl.testdata.UserPool;
import com.gsl.utils.dataprovider.ApiRowFilter;
import org.testng.annotations.Test;

import java.util.Set;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class ApiRerunFiltersUnitTest {

    @Test
    public void emptyRowFilterKeepsEveryRow() {
        assertTrue(ApiRowFilter.selected(ApiRowFilter.parse(""), "createArVoucherViaApi", 3));
        assertTrue(ApiRowFilter.selected(ApiRowFilter.parse(null), "createArVoucherViaApi", 3));
    }

    @Test
    public void rowFilterMatchesMethodAndIndexCaseInsensitively() {
        Set<String> w = ApiRowFilter.parse(" createArVoucherViaApi:9 , CREATEARVOUCHERVIAAPI:17,");
        assertTrue(ApiRowFilter.selected(w, "createArVoucherViaApi", 9));
        assertTrue(ApiRowFilter.selected(w, "createArVoucherViaApi", 17));
        assertFalse(ApiRowFilter.selected(w, "createArVoucherViaApi", 10));
        assertFalse(ApiRowFilter.selected(w, "createArVoucherNegativeBoundaryViaApi", 9));
    }

    @Test
    public void excludedUsernamesAreMatchedCaseInsensitively() {
        Set<String> ex = Set.of("abarman");
        assertTrue(UserPool.isExcluded(ex, "ABarman"));
        assertTrue(UserPool.isExcluded(ex, " abarman "));
        assertFalse(UserPool.isExcluded(ex, "webapi1"));
        assertFalse(UserPool.isExcluded(ex, null));
        assertFalse(UserPool.isExcluded(Set.of(), "abarman"));
    }
}
