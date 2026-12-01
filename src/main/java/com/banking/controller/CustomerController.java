
package com.banking.controller;

import com.banking.dto.CustomerRequest;
import com.banking.dto.CustomerResponse;
import com.banking.dto.CustomerLoginRequest;
import com.banking.service.CustomerService;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // Customer Login
    @PostMapping("/customer-login")
    public ResponseEntity<CustomerResponse> customerLogin(
            @Valid @RequestBody CustomerLoginRequest request,
            HttpServletRequest httpRequest) {

        CustomerResponse response = customerService.customerLogin(
                request.getFullName(),
                request.getAccountNumber()
        );

        HttpSession oldSession = httpRequest.getSession(false);

        if (oldSession != null) {
            oldSession.invalidate();
        }

        HttpSession newSession = httpRequest.getSession(true);

        newSession.setAttribute("CUSTOMER_ID", response.getCustomerId());
        newSession.setAttribute("CUSTOMER_NAME", response.getFullName());

        return ResponseEntity.ok(response);
    }

    // Get Logged-in Customer Profile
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

    // Customer Logout
    @PostMapping("/customer-logout")
    public ResponseEntity<Void> customerLogout(HttpSession session) {

        session.invalidate();

        return ResponseEntity.noContent().build();
    }

    // Get All Customers
    @GetMapping
    public List<CustomerResponse> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    // Get Customer By ID
    @GetMapping("/{id}")
    public CustomerResponse getCustomerById(@PathVariable Long id) {
        return customerService.getCustomerById(id);
    }

    // Create Customer
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse createCustomer(
            @Valid @RequestBody CustomerRequest request) {

        return customerService.createCustomer(request);
    }

    // Update Customer
    @PutMapping("/{id}")
    public CustomerResponse updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request) {

        return customerService.updateCustomer(id, request);
    }

    // Delete Customer
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
    }
}
