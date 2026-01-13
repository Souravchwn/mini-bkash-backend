package com.minibkash.service;

import com.minibkash.entity.AuditLog;
import com.minibkash.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void log(UUID userId, String action, String resourceType, String resourceId,
                    Map<String, Object> details, String ipAddress, String userAgent, UUID correlationId) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .userId(userId)
                    .action(action)
                    .resourceType(resourceType)
                    .resourceId(resourceId)
                    .details(details)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .correlationId(correlationId)
                    .build();

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to save audit log", e);
        }
    }

    @Async
    public void logWithContext(UUID userId, String action, String resourceType, String resourceId, Map<String, Object> details) {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String ipAddress = getClientIP(request);
                String userAgent = request.getHeader("User-Agent");
                String correlationId = request.getHeader("X-Correlation-ID");
                UUID corrId = correlationId != null ? UUID.fromString(correlationId) : UUID.randomUUID();
                
                log(userId, action, resourceType, resourceId, details, ipAddress, userAgent, corrId);
            } else {
                log(userId, action, resourceType, resourceId, details, null, null, UUID.randomUUID());
            }
        } catch (Exception e) {
            log.error("Failed to log with context", e);
        }
    }

    public void logUserAction(UUID userId, String action, String resourceType, String resourceId, Object oldValue, Object newValue) {
        Map<String, Object> details = new HashMap<>();
        if (oldValue != null) {
            details.put("oldValue", oldValue);
        }
        if (newValue != null) {
            details.put("newValue", newValue);
        }
        logWithContext(userId, action, resourceType, resourceId, details);
    }

    public void logAdminAction(UUID adminId, String action, String resourceType, String resourceId, Map<String, Object> details) {
        Map<String, Object> enrichedDetails = new HashMap<>(details);
        enrichedDetails.put("adminAction", true);
        logWithContext(adminId, action, resourceType, resourceId, enrichedDetails);
    }

    private String getClientIP(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader != null && !xfHeader.isEmpty()) {
            return xfHeader.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
