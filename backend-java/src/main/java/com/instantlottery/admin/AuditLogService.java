package com.instantlottery.admin;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(UUID adminId, String action, String entityType, String entityId, String previousData, String newData) {
        AuditLog logEntry = new AuditLog();
        logEntry.setAdminId(adminId);
        logEntry.setAction(action);
        logEntry.setEntityType(entityType);
        logEntry.setEntityId(entityId);
        logEntry.setPreviousData(previousData);
        logEntry.setNewData(newData);
        auditLogRepository.save(logEntry);
    }
}
