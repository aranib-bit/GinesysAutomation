package com.gsl.pages.enums.SalesDistribution.Setup;

import com.gsl.enums.ISubModule;

/**
 * Sales &amp; Distribution module's Setup side-menu items (Customer / Channel).
 * Pairs human-readable name, shortCode, and group per {@link ISubModule}.
 */
public enum SetupMenuType implements ISubModule {

    CUSTOMER("Customer", "Customer", "Customers"),
    CHANNEL("Channel", "Channel", "Channels");

    private final String name;
    private final String shortCode;
    private final String group;

    SetupMenuType(String name, String shortCode, String group) {
        this.name = name;
        this.shortCode = shortCode;
        this.group = group;
    }

    @Override public String getName() { return name; }
    @Override public String getShortCode() { return shortCode; }
    @Override public String getGroup() { return group; }
}
