package com.gsl.pages.enums.SalesDistribution;

public enum MainMenuType {
    SETUP("Setup"),
    OPERATIONS("Operations");

    private final String name;

    MainMenuType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
