package dev.alphasolutions.migration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@ConfigurationProperties(prefix = "demo.users")
public record DemoUsersProperties(String userPassword, String adminPassword) {

    // Boot 3: constructor binding is the default for records, so no @ConstructorBinding is needed.
    // (Boot 2.7 required @ConstructorBinding, and in 3.0 the annotation moved packages.)

    @Configuration
    @EnableConfigurationProperties(DemoUsersProperties.class)
    static class Registration {
    }
}
