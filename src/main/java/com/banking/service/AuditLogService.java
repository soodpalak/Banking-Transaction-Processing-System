
package com.banking.service;

import com.banking.dto.AuditLogResponse;
import com.banking.entity.TransactionAudit;
import com.banking.repository.TransactionAuditRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final TransactionAuditRepository transactionAuditRepository;

    public AuditLogService(TransactionAuditRepository transactionAuditRepository) {
        this.transactionAuditRepository = transactionAuditRepository;
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(Pageable pageable) {

        return transactionAuditRepository.findAll(pageable)
                .map(this::convertToResponse);
    }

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

