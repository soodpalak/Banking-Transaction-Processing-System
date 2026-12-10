
package com.banking.security;

import java.util.List;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
// Configures application security, authentication and access permissions.
@Configuration
public class SecurityConfig {
    // Configures BCrypt password hashing for secure password storage.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    // Creates the in-memory user used for admin authentication.
    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder,
            @Value("${app.security.username}") String username,
            @Value("${app.security.password}") String password) {

        var user = User.withUsername(username)
                .password(passwordEncoder.encode(password))
                .roles("USER")
                .build();

        return new InMemoryUserDetailsManager(user);
    }
    // Configures CORS to allow requests from the frontend application.
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
                List.of("http://localhost:5173")
        );

        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "DELETE", "OPTIONS")
        );

        configuration.setAllowedHeaders(
                List.of("Authorization", "Content-Type")
        );
// Allows session cookies and credentials in cross-origin requests.
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/api/**", configuration);

        return source;
    }
    // Defines session management, endpoint permissions and authentication mechanisms.
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
// Defines which API endpoints are public and which require authentication.
                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/admin/login",
                                "/api/customers/activate",
                                "/api/customers/verify-activation",
                                "/api/customers/customer-login"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/customers/my-profile"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/customers/transaction-pin",
                                "/api/customers/customer-logout"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/accounts/my-accounts",
                                "/api/accounts/lookup/**",
                                "/api/accounts/search-recipients",
                                "/api/transactions/customer/history"
                        ).permitAll()


                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/transactions/customer/**"
                                ).permitAll()

// Beneficiary APIs use customer session authentication in the controller.
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/beneficiaries/verify/**",
                                        "/api/beneficiaries/account/**"
                                ).permitAll()

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/beneficiaries/**"
                                ).permitAll()

                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        "/api/beneficiaries/**"
                                ).permitAll()

                                .requestMatchers("/api/**").authenticated()


                        .anyRequest().permitAll()
                )
// Configures admin login with custom JSON success and failure responses.
                .formLogin(form -> form
                        .loginProcessingUrl("/api/admin/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
                            response.setStatus(HttpServletResponse.SC_OK);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    "{\"message\":\"Admin login successful\"}"
                            );
                        })
                        .failureHandler((request, response, exception) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    "{\"message\":\"Invalid username or password\"}"
                            );
                        })
                )
                // Configures admin logout and invalidates the active session.
                .logout(logout -> logout
                        .logoutUrl("/api/admin/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .logoutSuccessHandler((request, response, authentication) -> {
                            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                        })
                )
// Returns a JSON response when authentication is required but missing.
                .httpBasic(basic -> basic
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    "{\"message\":\"Authentication required\"}"
                            );
                        })
                );

        return http.build();
    }
}
