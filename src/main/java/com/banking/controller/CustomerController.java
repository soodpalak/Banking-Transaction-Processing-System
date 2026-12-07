
package com.banking.controller;

import com.banking.dto.CustomerActivationRequest;
import com.banking.dto.CustomerLoginRequest;
import com.banking.dto.CustomerRequest;
import com.banking.dto.CustomerResponse;
import com.banking.service.CustomerService;
import com.banking.dto.CustomerActivationVerificationRequest;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import com.banking.dto.CustomerPinRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping("/verify-activation")
    public ResponseEntity<String> verifyCustomerActivation(
            @Valid @RequestBody CustomerActivationVerificationRequest request) {

        customerService.verifyCustomerActivation(
                request.getAccountNumber(),
                request.getActivationCode()
        );

        return ResponseEntity.ok("Activation code verified successfully");
    }

    @PostMapping("/activate")
    public ResponseEntity<CustomerResponse> activateCustomer(
            @Valid @RequestBody CustomerActivationRequest request) {

        CustomerResponse response = customerService.activateCustomer(
                request.getAccountNumber(),
                request.getActivationCode(),
                request.getPassword()
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/customer-login")
    public ResponseEntity<CustomerResponse> customerLogin(
            @Valid @RequestBody CustomerLoginRequest request,
            HttpServletRequest httpRequest) {

        CustomerResponse response = customerService.customerLogin(
                request.getAccountNumber(),
                request.getPassword()
        );

        HttpSession oldSession = httpRequest.getSession(false);

        if (oldSession != null) {
            oldSession.invalidate();
        }

        HttpSession newSession = httpRequest.getSession(true);

        newSession.setAttribute("CUSTOMER_ID", response.getCustomerId());
        newSession.setAttribute("CUSTOMER_NAME", response.getFullName());
        newSession.setAttribute(
                "CUSTOMER_ACCOUNT_NUMBER",
                request.getAccountNumber().trim()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/my-profile")
    public CustomerResponse getMyProfile(HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        return customerService.getCustomerById(customerId);
    }

    @PostMapping("/transaction-pin")
    public ResponseEntity<String> setTransactionPin(
            @Valid @RequestBody CustomerPinRequest request,
            HttpSession session) {

        Long customerId = (Long) session.getAttribute("CUSTOMER_ID");

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer login required"
            );
        }

        customerService.setTransactionPin(customerId, request.getPin());

        return ResponseEntity.ok("Transaction PIN set successfully");
    }


    @PostMapping("/customer-logout")
    public ResponseEntity<Void> customerLogout(HttpSession session) {

        session.invalidate();

        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public List<CustomerResponse> getAllCustomers() {
        return customerService.getAllCustomers();
    }
    @PostMapping("/{id}/activation-code")
    public ResponseEntity<CustomerResponse> regenerateActivationCode(
            @PathVariable Long id) {

        CustomerResponse response =
                customerService.regenerateActivationCode(id);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public CustomerResponse getCustomerById(@PathVariable Long id) {
        return customerService.getCustomerById(id);
    }


    @GetMapping("/page")
    public Page<CustomerResponse> getCustomersPage(
            @RequestParam(defaultValue = "") String search,
            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        return customerService.getCustomersPage(search, pageable);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse createCustomer(
            @Valid @RequestBody CustomerRequest request) {

        return customerService.createCustomer(request);
    }

    @PutMapping("/{id}")
    public CustomerResponse updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request) {

        return customerService.updateCustomer(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
    }
}
