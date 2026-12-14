
package com.banking.security;

import com.banking.entity.Account;
import com.banking.repository.AccountRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
// Intercepts customer requests to ensure the associated bank account is active.
@Component
public class CustomerAccountStatusInterceptor implements HandlerInterceptor {

    private final AccountRepository accountRepository;
    // Injects AccountRepository to verify the customer's account status.
    public CustomerAccountStatusInterceptor(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }
    // Checks the customer's session and account status before processing a request.
    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {

        HttpSession session = request.getSession(false);
// Allows requests that do not have an authenticated customer session.
        if (session == null || session.getAttribute("CUSTOMER_ID") == null) {
            return true;
        }

        String accountNumber =
                (String) session.getAttribute("CUSTOMER_ACCOUNT_NUMBER");
// Invalidates the session if the customer account number is missing.
        if (accountNumber == null) {
            session.invalidate();
            return rejectRequest(response);
        }

        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElse(null);
// Prevents access when the account does not exist or is not active.
        if (account == null || !"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            session.invalidate();
            return rejectRequest(response);
        }

        return true;
    }
    // Returns an unauthorized response when the customer's account is inactive.
    private boolean rejectRequest(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"message\":\"Your account is inactive. Please contact the bank administrator.\"}"
        );
        return false;
    }
}

