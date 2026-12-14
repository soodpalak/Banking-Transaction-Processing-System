
package com.banking.repository;

import com.banking.entity.Customer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


import java.util.Optional;
// Provides database operations for retrieving and managing customer records.
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    // Finds a customer using their registered email address.
    Optional<Customer> findByEmail(String email);

    Optional<Customer> findByPhone(String phone);
    // Acquires an exclusive lock to prevent concurrent modifications to customer data.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Customer c WHERE c.customerId = :customerId")
    Optional<Customer> findByIdForUpdate(
            @Param("customerId") Long customerId
    );
    // Searches customers by name, email, phone number or customer ID with pagination.
    @Query("""
    SELECT c FROM Customer c
    WHERE (
        :search = ''
        OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
        OR c.phone LIKE CONCAT('%', :search, '%')
        OR (:customerId IS NOT NULL AND c.customerId = :customerId)
    )
    """)
    Page<Customer> searchCustomers(
            @Param("search") String search,
            @Param("customerId") Long customerId,
            Pageable pageable
    );

}
