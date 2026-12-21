package demo;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@SpringBootApplication
public class App {
    public static void main(String[] args) { SpringApplication.run(App.class, args); }

    @RestController
    static class CustomerController {
        @GetMapping("/api/customers")
        public List<String> list() { return List.of("Ada", "Grace"); }

        @GetMapping("/api/customers/{id}")
        public String get(@PathVariable long id) { return "customer " + id; }
    }

    @RestController
    static class PublicController {
        @GetMapping("/public/ping")
        public String ping() { return "pong"; }

        @GetMapping("/public/broken")
        public String broken() { throw new IllegalStateException("boom"); }

        @GetMapping("/public/missing")
        public String missing() { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "nothing here"); }
    }

    @Configuration
    static class SecurityConfig {
        @Value("${probe.permit-error:false}")
        boolean permitError;

        @Bean
        SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
            http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    if (permitError) {
                        auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    }
                    auth.requestMatchers("/public/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("USER", "ADMIN")
                        .anyRequest().hasRole("ADMIN");
                })
                .httpBasic(Customizer.withDefaults());
            return http.build();
        }
    }
}
