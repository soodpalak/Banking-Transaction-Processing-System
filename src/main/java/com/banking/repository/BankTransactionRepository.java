
package com.banking.repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.banking.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BankTransactionRepository
        extends JpaRepository<BankTransaction, String> {

    List<BankTransaction> findByStatus(String status);

    List<BankTransaction> findByType(String type);
    long countByStatus(String status);
    List<BankTransaction> findTop10ByOrderByCreatedAtDesc();
    Page<BankTransaction> findByStatusAndType(
            String status,
            String type,
            Pageable pageable
    );
}

