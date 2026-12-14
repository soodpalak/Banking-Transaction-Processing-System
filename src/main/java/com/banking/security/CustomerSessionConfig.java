
package com.banking.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
// Configures customer session-related request interceptors.
@Configuration
public class CustomerSessionConfig implements WebMvcConfigurer {

    private final CustomerAccountStatusInterceptor customerAccountStatusInterceptor;
    // Injects the interceptor responsible for checking customer account status.
    public CustomerSessionConfig(
            CustomerAccountStatusInterceptor customerAccountStatusInterceptor) {
        this.customerAccountStatusInterceptor = customerAccountStatusInterceptor;
    }
    // Applies account status validation to protected customer API endpoints.
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(customerAccountStatusInterceptor)
                .addPathPatterns(
                        "/api/customers/my-profile",
                        "/api/customers/transaction-pin",
                        "/api/accounts/my-accounts",
                        "/api/accounts/lookup/**",
                        "/api/accounts/search-recipients",
                        "/api/transactions/customer/**"
                );
    }
}

