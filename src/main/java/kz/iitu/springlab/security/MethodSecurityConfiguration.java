package kz.iitu.springlab.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Lab 10, task 3.2: turns on @PreAuthorize. The rule then travels with the method,
 * so it holds no matter which controller calls the service.
 */
@Configuration
@EnableMethodSecurity
public class MethodSecurityConfiguration {
}
