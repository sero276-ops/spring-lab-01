package kz.iitu.springlab.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Lab 13, task 4: the explicit permission for the load-test endpoint. A separate filter chain,
 * checked BEFORE the lab 10 chain (@Order(1)), that matches only GET /api/slow. It exists only in
 * the "perf" profile; without that profile /api/slow does not exist and the lab 10 chain's
 * denyAll() still closes everything nobody listed.
 */
@Configuration
@Profile("perf")
public class PerfSecurityConfiguration {

    @Bean
    @Order(1)
    SecurityFilterChain slowEndpointChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/slow")
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            // the load generator keeps no cookies: do not create 2000 sessions
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(cache -> cache.disable());
        return http.build();
    }
}
