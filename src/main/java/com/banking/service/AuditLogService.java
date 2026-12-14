
package com.banking.service;

import com.banking.dto.AuditLogResponse;
import com.banking.entity.TransactionAudit;
import com.banking.repository.TransactionAuditRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
// Handles retrieval and conversion of transaction audit log records.
@Service
public class AuditLogService {

    private final TransactionAuditRepository transactionAuditRepository;
    // Injects the repository used to retrieve transaction audit records.
    public AuditLogService(TransactionAuditRepository transactionAuditRepository) {
        this.transactionAuditRepository = transactionAuditRepository;
    }
    // Retrieves audit logs with pagination and converts them into response DTOs.
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(Pageable pageable) {

        return transactionAuditRepository.findAll(pageable)
                .map(this::convertToResponse);
    }
    // Converts a TransactionAudit entity into an AuditLogResponse DTO.
    private AuditLogResponse convertToResponse(TransactionAudit audit) {

        String transactionId = audit.getTransaction() == null
                ? null
                : audit.getTransaction().getTransactionId();

        return new AuditLogResponse(
                audit.getAuditId(),
                transactionId,
                audit.getEventType(),
                audit.getEventTimestamp(),
                audit.getThreadName(),
                audit.getDurationMs(),
                audit.getDetails()
        );
    }
}

