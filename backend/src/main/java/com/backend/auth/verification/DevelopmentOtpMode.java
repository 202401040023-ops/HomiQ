package com.backend.auth.verification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
public class DevelopmentOtpMode {

    private final Environment environment;
    private final boolean enabled;

    public DevelopmentOtpMode(
            Environment environment,
            @Value("${app.auth.dev-otp.enabled:false}") boolean enabled) {
        this.environment = environment;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled
                && environment.acceptsProfiles(Profiles.of("dev"))
                && !environment.acceptsProfiles(Profiles.of("prod"));
    }
}
