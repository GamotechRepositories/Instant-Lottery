package com.instantlottery.admin;

import com.instantlottery.user.User;
import com.instantlottery.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void record(UUID adminId, String action, String entityType, String entityId, String previousData, String newData) {
        record(adminId, null, action, entityType, entityId, previousData, newData, null, null);
    }

    @Transactional
    public void record(UUID adminId, String module, String action, String entityType, String entityId,
                       String previousData, String newData, String reason, String ipAddress) {
        AuditLog logEntry = new AuditLog();
        logEntry.setAdminId(adminId);
        if (adminId != null) {
            userRepository.findById(adminId).ifPresent(admin -> {
                logEntry.setAdminName(admin.getUsername());
                logEntry.setAdminRole(admin.getRole() != null ? admin.getRole().name() : null);
            });
        }
        logEntry.setModule(module != null ? module : entityType);
        logEntry.setAction(action);
        logEntry.setEntityType(entityType);
        logEntry.setEntityId(entityId);
        logEntry.setPreviousData(previousData);
        logEntry.setNewData(newData);
        logEntry.setReason(reason);
        logEntry.setIpAddress(ipAddress);
        auditLogRepository.save(logEntry);
    }
}
