package com.busgo.common.audit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class AuditService {

    public void log(String action, String entityType, UUID entityId, UUID performedBy, Object details) {
        log.info("AUDIT: Action={} EntityType={} EntityId={} PerformedBy={} Details={}", 
            action, entityType, entityId, performedBy, details);
        // Persist to audit_logs table logic here
    }
}
