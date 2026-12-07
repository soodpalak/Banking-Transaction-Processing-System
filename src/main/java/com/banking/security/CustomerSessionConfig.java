
package com.banking.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CustomerSessionConfig implements WebMvcConfigurer {

    private final CustomerAccountStatusInterceptor customerAccountStatusInterceptor;

    public CustomerSessionConfig(
            CustomerAccountStatusInterceptor customerAccountStatusInterceptor) {
        this.customerAccountStatusInterceptor = customerAccountStatusInterceptor;
    }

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

