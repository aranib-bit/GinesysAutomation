package com.gsl.pages.SalesDistribution.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerListPageBase;

/**
 * List page for Sales Distribution Channel (Sales &amp; Distribution -> Setup -> Channel).
 * Extends {@link SubLedgerListPageBase} configured for {@link SubLedgerDomain#CHANNEL}.
 */
public class ChannelListPage extends SubLedgerListPageBase<ChannelAdd, ChannelListPage> {

    public ChannelListPage() {
        super(SubLedgerDomain.CHANNEL, ChannelAdd::new);
    }
}
