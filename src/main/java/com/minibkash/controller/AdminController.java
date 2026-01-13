package com.minibkash.controller;

import com.minibkash.dto.request.UpdateLimitRequest;
import com.minibkash.dto.request.UpdateUserStatusRequest;
import com.minibkash.dto.response.PagedResponse;
import com.minibkash.dto.response.TransactionLimitResponse;
import com.minibkash.dto.response.UserResponse;
import com.minibkash.entity.TransactionLimit;
import com.minibkash.entity.User;
import com.minibkash.entity.UserStatus;
import com.minibkash.exception.ResourceNotFoundException;
import com.minibkash.repository.UserRepository;
import com.minibkash.service.AuditService;
import com.minibkash.service.TransactionLimitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin", description = "Admin management endpoints")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final TransactionLimitService limitService;
    private final AuditService auditService;

    @GetMapping("/users")
    @Operation(summary = "List all users", description = "Get list of all users (admin only)")
    public ResponseEntity<PagedResponse<UserResponse>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<User> users = userRepository.findAll(pageable);
        
        PagedResponse<UserResponse> response = PagedResponse.<UserResponse>builder()
                .content(users.getContent().stream()
                        .map(this::toUserResponse)
                        .collect(Collectors.toList()))
                .page(users.getNumber())
                .size(users.getSize())
                .totalElements(users.getTotalElements())
                .totalPages(users.getTotalPages())
                .last(users.isLast())
                .build();
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user details", description = "Get detailed user information (admin only)")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));
        return ResponseEntity.ok(toUserResponse(user));
    }

    @PutMapping("/users/{userId}/status")
    @Operation(summary = "Update user status", description = "Update user account status (admin only)")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserStatusRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal String adminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));
        
        UserStatus oldStatus = user.getStatus();
        user.setStatus(request.getStatus());
        userRepository.save(user);
        
        // Audit log
        Map<String, Object> details = new HashMap<>();
        details.put("oldStatus", oldStatus);
        details.put("newStatus", request.getStatus());
        details.put("targetUserId", userId);
        auditService.logAdminAction(UUID.fromString(adminId), "UPDATE_USER_STATUS", "USER", userId.toString(), details);
        
        log.info("Admin updating user status: adminId={}, userId={}, oldStatus={}, newStatus={}", 
                adminId, userId, oldStatus, request.getStatus());
        
        return ResponseEntity.ok(toUserResponse(user));
    }

    @GetMapping("/users/{userId}/limits")
    @Operation(summary = "Get user transaction limits", description = "Get user's transaction limits (admin only)")
    public ResponseEntity<TransactionLimitResponse> getUserLimits(
            @PathVariable UUID userId,
            @org.springframework.security.core.annotation.AuthenticationPrincipal String adminId) {
        
        // Audit log
        auditService.logAdminAction(UUID.fromString(adminId), "VIEW_USER_LIMITS", "TRANSACTION_LIMIT", userId.toString(), new HashMap<>());
        
        TransactionLimit limit = limitService.getLimitByUserId(userId);
        return ResponseEntity.ok(toLimitResponse(limit));
    }

    @PutMapping("/users/{userId}/limits")
    @Operation(summary = "Update user transaction limits", description = "Update user's transaction limits (admin only)")
    public ResponseEntity<TransactionLimitResponse> updateUserLimits(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateLimitRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal String adminId) {
        
        TransactionLimit oldLimit = limitService.getLimitByUserId(userId);
        
        TransactionLimit limit = limitService.updateLimit(
                userId,
                request.getDailyLimit(),
                request.getPerTransactionLimit(),
                request.getMonthlyLimit()
        );
        
        // Audit log
        Map<String, Object> details = new HashMap<>();
        details.put("oldDailyLimit", oldLimit.getDailyLimit());
        details.put("newDailyLimit", limit.getDailyLimit());
        details.put("oldPerTransactionLimit", oldLimit.getPerTransactionLimit());
        details.put("newPerTransactionLimit", limit.getPerTransactionLimit());
        details.put("oldMonthlyLimit", oldLimit.getMonthlyLimit());
        details.put("newMonthlyLimit", limit.getMonthlyLimit());
        details.put("targetUserId", userId);
        auditService.logAdminAction(UUID.fromString(adminId), "UPDATE_USER_LIMITS", "TRANSACTION_LIMIT", userId.toString(), details);
        
        log.info("Admin updating user limits: adminId={}, userId={}, dailyLimit={}, perTxLimit={}, monthlyLimit={}", 
                adminId, userId, request.getDailyLimit(), request.getPerTransactionLimit(), request.getMonthlyLimit());
        
        return ResponseEntity.ok(toLimitResponse(limit));
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private TransactionLimitResponse toLimitResponse(TransactionLimit limit) {
        return TransactionLimitResponse.builder()
                .userId(limit.getUser().getId())
                .dailyLimit(limit.getDailyLimit())
                .perTransactionLimit(limit.getPerTransactionLimit())
                .monthlyLimit(limit.getMonthlyLimit())
                .build();
    }
}
