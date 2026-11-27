package com.gsl.pages.SalesDistribution.Setup;

import com.gsl.enums.SubLedgerDomain;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerFooterBase;
import com.gsl.pages.pagecomponent.Common.subledger.SubLedgerMasterWindow;

/**
 * Facade page object for Add Channel modal window (Sales &amp; Distribution -> Setup -> Channel -> Add).
 * Extends {@link SubLedgerMasterWindow} configured for {@link SubLedgerDomain#CHANNEL}.
 */
public class ChannelAdd extends SubLedgerMasterWindow {

    public static final String WINDOW_CONTAINER = SubLedgerFooterBase.WINDOW_CONTAINER;

    public ChannelAdd() {
        super(SubLedgerDomain.CHANNEL);
    }

    // ── Header Setters ────────────────────────────────────────────────────────

    public ChannelAdd setChannelId(String channelId) {
        setSubLedgerId(channelId);
        return this;
    }

    public ChannelAdd setChannelName(String channelName) {
        setName(channelName);
        return this;
    }

    @Override
    public ChannelAdd setAlias(String alias) {
        super.setAlias(alias);
        return this;
    }
}
