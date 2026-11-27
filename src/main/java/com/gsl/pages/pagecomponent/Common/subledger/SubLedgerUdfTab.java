package com.gsl.pages.pagecomponent.Common.subledger;

import com.gsl.enums.SubLedgerTab;
import com.gsl.utils.Selenium.tab.ExtJsTabs;

/**
 * Common User Defined Fields (UDF) tab coordinator inside any Sub-Ledger Add/Edit modal window.
 */
public class SubLedgerUdfTab {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    public SubLedgerUdfTab switchToTab() {
        ExtJsTabs.select(WINDOW_CONTAINER, SubLedgerTab.USER_DEFINED_FIELDS.label());
        return this;
    }
}

