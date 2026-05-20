package com.staffsync.service;

import com.staffsync.model.reporting.AuditLog;
import com.staffsync.repository.reporting.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Logs an action asynchronously to SQL Server so it never blocks the main flow.
     */
    @Async
    @Transactional("sqlServerTransactionManager")
    public void log(Long userId, String userEmail, String action,
                    String entityType, Long entityId, String description) {
        try {
            AuditLog entry = AuditLog.builder()
                    .userId(userId)
                    .userEmail(userEmail)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .description(description)
                    .build();
            auditLogRepository.save(entry);
        } catch (Exception e) {
            // Audit failure must never break core functionality
            log.error("Failed to write audit log: action={}, entity={}/{}", action, entityType, entityId, e);
        }
    }

    @Async
    @Transactional("sqlServerTransactionManager")
    public void logLogin(Long userId, String userEmail) {
        log(userId, userEmail, "LOGIN", "USER", userId, "User logged in");
    }

    @Async
    @Transactional("sqlServerTransactionManager")
    public void logLogout(Long userId, String userEmail) {
        log(userId, userEmail, "LOGOUT", "USER", userId, "User logged out");
    }
}
