package com.backend.auth.verification;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DevelopmentOtpModeTest {

    @Test
    void enablesOnlyWhenExplicitlyEnabledUnderDevProfile() {
        MockEnvironment devEnvironment = new MockEnvironment();
        devEnvironment.setActiveProfiles("dev");
        MockEnvironment productionEnvironment = new MockEnvironment();
        productionEnvironment.setActiveProfiles("prod");
        MockEnvironment combinedEnvironment = new MockEnvironment();
        combinedEnvironment.setActiveProfiles("dev", "prod");

        assertTrue(new DevelopmentOtpMode(devEnvironment, true).isEnabled());
        assertFalse(new DevelopmentOtpMode(devEnvironment, false).isEnabled());
        assertFalse(new DevelopmentOtpMode(productionEnvironment, true).isEnabled());
        assertFalse(new DevelopmentOtpMode(combinedEnvironment, true).isEnabled());
    }
}
