
package com.banking.security;

import com.banking.entity.Account;
import com.banking.repository.AccountRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
public class CustomerAccountStatusInterceptor implements HandlerInterceptor {

    private final AccountRepository accountRepository;

    public CustomerAccountStatusInterceptor(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("CUSTOMER_ID") == null) {
            return true;
        }

        String accountNumber =
                (String) session.getAttribute("CUSTOMER_ACCOUNT_NUMBER");

        if (accountNumber == null) {
            session.invalidate();
            return rejectRequest(response);
        }

        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElse(null);

        if (account == null || !"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            session.invalidate();
            return rejectRequest(response);
        }

        return true;
    }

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

