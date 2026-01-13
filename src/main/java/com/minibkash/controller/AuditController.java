package com.minibkash.controller;

import com.minibkash.dto.response.AuditLogResponse;
import com.minibkash.dto.response.PagedResponse;
import com.minibkash.entity.AuditLog;
import com.minibkash.repository.AuditLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@Tag(name = "Audit", description = "Audit log endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AuditController {

    private final AuditLogRepository auditLogRepository;

    @GetMapping("/my-logs")
    @Operation(summary = "Get my audit logs", description = "Get audit logs for the authenticated user")
    public ResponseEntity<PagedResponse<AuditLogResponse>> getMyAuditLogs(
            @AuthenticationPrincipal String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AuditLog> logs = auditLogRepository.findByUserIdOrderByCreatedAtDesc(UUID.fromString(userId), pageable);
        
        return ResponseEntity.ok(toPagedResponse(logs));
    }

    @GetMapping("/admin/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get user audit logs", description = "Get audit logs for a specific user (admin only)")
    public ResponseEntity<PagedResponse<AuditLogResponse>> getUserAuditLogs(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AuditLog> logs = auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        
        return ResponseEntity.ok(toPagedResponse(logs));
    }

    @GetMapping("/admin/correlation/{correlationId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get logs by correlation ID", description = "Get all audit logs for a correlation ID (admin only)")
    public ResponseEntity<PagedResponse<AuditLogResponse>> getLogsByCorrelationId(
            @PathVariable UUID correlationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AuditLog> logs = auditLogRepository.findByCorrelationId(correlationId, pageable);
        
        return ResponseEntity.ok(toPagedResponse(logs));
    }

    private PagedResponse<AuditLogResponse> toPagedResponse(Page<AuditLog> logs) {
        return PagedResponse.<AuditLogResponse>builder()
                .content(logs.getContent().stream()
                        .map(this::toResponse)
                        .collect(Collectors.toList()))
                .page(logs.getNumber())
                .size(logs.getSize())
                .totalElements(logs.getTotalElements())
                .totalPages(logs.getTotalPages())
                .last(logs.isLast())
                .build();
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .userId(log.getUserId())
                .action(log.getAction())
                .resourceType(log.getResourceType())
                .resourceId(log.getResourceId())
                .details(log.getDetails())
                .ipAddress(log.getIpAddress())
                .correlationId(log.getCorrelationId())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
