package dev.alphasolutions.migration.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Boot 2.7 version (removed in Spring Security 6):
 *
 * <pre>
 * &#64;Configuration
 * &#64;EnableWebSecurity
 * &#64;EnableGlobalMethodSecurity(prePostEnabled = true)
 * public class SecurityConfig extends WebSecurityConfigurerAdapter {
 *     &#64;Override
 *     protected void configure(HttpSecurity http) throws Exception {
 *         http.csrf().disable()
 *             .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
 *             .and()
 *             .authorizeRequests()
 *                 .antMatchers(HttpMethod.GET, "/api/**").hasAnyRole("USER", "ADMIN")
 *                 .antMatchers("/actuator/health").permitAll()
 *                 .anyRequest().hasRole("ADMIN")
 *             .and()
 *             .httpBasic();
 *     }
 * }
 * </pre>
 *
 * Spring Security 6: a {@link SecurityFilterChain} bean, the lambda DSL, and
 * {@code authorizeHttpRequests} / {@code requestMatchers}.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable) // stateless API, basic auth, no browser session
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/**").hasAnyRole("USER", "ADMIN")
                        // DELETE is further restricted with @PreAuthorize on the controller
                        .anyRequest().hasRole("ADMIN"))
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * Demo users only. In a real service these come from a database or an identity provider.
     * The passwords are read from properties so nothing is hard-coded.
     */
    @Bean
    UserDetailsService users(PasswordEncoder encoder, DemoUsersProperties props) {
        return new InMemoryUserDetailsManager(
                User.withUsername("user").password(encoder.encode(props.userPassword())).roles("USER").build(),
                User.withUsername("admin").password(encoder.encode(props.adminPassword())).roles("ADMIN").build());
    }
}
