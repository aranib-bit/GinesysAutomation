package com.gsl.rules.edit;

import java.util.Set;

/** Data only: which module a page belongs to and which families it belongs to (a family may span modules). */
public record PageProfile(String page, String module, Set<String> families) {

    public PageProfile {
        families = Set.copyOf(families);
    }

    public static PageProfile of(String page, String module, String... families) {
        return new PageProfile(page, module, Set.of(families));
    }

    public boolean inFamily(String family) {
        return families.contains(family);
    }
}
