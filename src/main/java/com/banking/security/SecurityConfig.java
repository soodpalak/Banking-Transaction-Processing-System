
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

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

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

        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/api/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/customers/activate",
                                "/api/customers/verify-activation"
                        ).permitAll()
                        // Customer login
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/customers/customer-login"
                        ).permitAll()

                        // Customer profile
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/customers/my-profile"
                        ).permitAll()
// Customer transaction PIN setup
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/customers/transaction-pin"
                                ).permitAll()
                        // Customer logout
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/customers/customer-logout"
                        ).permitAll()

                        // Customer accounts
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/accounts/my-accounts"
                        ).permitAll()

                        // Customer account lookup
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/accounts/lookup/**"
                        ).permitAll()

                        // Customer transactions
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/transactions/customer/**"
                        ).permitAll()

                        // Customer transaction history
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/transactions/customer/history"
                        ).permitAll()

                        // Remaining APIs require admin authentication
                        .requestMatchers("/api/**").authenticated()

                        .anyRequest().permitAll()
                )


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
