
package com.banking.controller;

import com.banking.dto.AuditLogResponse;
import com.banking.service.AuditLogService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
// Handles API requests for retrieving transaction and account audit logs.
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    // Injects AuditLogService to fetch audit log records.
    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }
    // Retrieves audit logs with pagination support.
    @GetMapping
    public ResponseEntity<Page<AuditLogResponse>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
// Validates pagination parameters to prevent invalid requests.
        if (page < 0 || size < 1 || size > 100) {
            return ResponseEntity.badRequest().build();
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "eventTimestamp")
        );

        return ResponseEntity.ok(
                auditLogService.getAuditLogs(pageable)
        );
    }
}

