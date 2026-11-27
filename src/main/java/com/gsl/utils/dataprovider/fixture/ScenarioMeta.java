package com.gsl.utils.dataprovider.fixture;

import java.util.Set;

/**
 * Structured metadata contract for scenario enums ({@code *ScenarioType}) per
 * {@code SCENARIO_NAMING_AND_COVERAGE_GUIDE.md} section 4 and
 * {@code TEST_DESCRIPTION_AND_TEST_DATA_BOX_GUIDE.md} section 1.4.
 */
public interface ScenarioMeta {

    enum Kind {
        POSITIVE,
        NEGATIVE,
        BOUNDARY,
        INLINE,
        PERMISSION
    }

    enum Coverage {
        UI_MANDATORY,
        BUSINESS_MANDATORY,
        UI_AND_BUSINESS_MANDATORY,
        TAB_FULL_GENERAL,
        TAB_FULL_PROCUREMENT,
        TAB_FULL_SALES,
        TAB_FULL_FINANCE,
        TAB_FULL_PRODUCTION,
        ALL_FIELDS
    }

    enum Entitlement {
        DEFAULT_USER,
        ROLE_RESTRICTED,
        PROFILE_FLAG_ON,
        PROFILE_FLAG_OFF,
        ACTION_DENIED
    }

    Kind kind();

    Coverage coverage();

    Set<String> tabs();

    default Entitlement entitlement() {
        return Entitlement.DEFAULT_USER;
    }

    String description();
}
