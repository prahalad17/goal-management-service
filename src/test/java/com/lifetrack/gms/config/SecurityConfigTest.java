package com.lifetrack.gms.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigTest {

    @Test
    void parsesAndTrimsConfiguredAudiences() {
        assertThat(SecurityConfig.parseAudiences(" orders-api, billing-api ,, "))
                .containsExactly("orders-api", "billing-api");
    }

    @Test
    void returnsNoAudiencesForBlankConfiguration() {
        assertThat(SecurityConfig.parseAudiences(" ,  ")).isEmpty();
    }

    @Test
    void rejectsAudienceConfigurationThatContainsOnlySeparators() {
        assertThatThrownBy(() -> SecurityConfig.requireAudiences(" ,  "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("OAUTH2_AUDIENCES");
    }
}
