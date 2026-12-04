package kz.iitu.springlab.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Lab 10: the security filter chain.
 * Rules are checked top to bottom and the first match wins, so specific patterns go first
 * and the last line is denyAll(): an endpoint nobody remembered to secure is closed, not open.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // internal dispatches: "/" -> index.html (FORWARD) and the error page (ERROR)
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                // anonymous
                .requestMatchers("/", "/index.html", "/login", "/css/**", "/error").permitAll()
                // user and administrator may read the catalogue
                .requestMatchers(HttpMethod.GET, "/books/**").hasAnyRole("USER", "ADMIN")
                // create, edit, delete
                .requestMatchers("/books/**").hasRole("ADMIN")
                // the REST API: reading for both roles
                .requestMatchers(HttpMethod.GET, "/api/books/**").hasAnyRole("USER", "ADMIN")
                // DELIBERATELY loose: any logged-in user passes this rule. It plays the "second
                // controller somebody forgot to lock down"; @PreAuthorize on BookService still
                // refuses a USER (task 3.2, checklist item 9).
                .requestMatchers("/api/books/**").authenticated()
                // Lab 13: lending a book (and its e-mail) is for any logged-in reader
                .requestMatchers("/api/loans/**").hasAnyRole("USER", "ADMIN")
                // Lab 13: health is public; the caches and metrics are only for the administrator
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                // administrator area
                .requestMatchers("/admin/**", "/h2-console/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            // Variant 1: our own login page at /login (templates/login.html);
            // a failed login comes back as /login?error
            .formLogin(form -> form
                .loginPage("/login")
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll())
            // CSRF stays ON for the whole application. Only the H2 console is excluded:
            // it is a third-party servlet whose forms know nothing about our token.
            .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
            // the H2 console is built from frames; allow frames from our own origin only
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
        return http.build();
    }

    /** Answers "is this the right password?" — BCrypt with a random salt per hash, cost 10. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
