package com.minibkash.controller;

import com.minibkash.dto.response.WalletResponse;
import com.minibkash.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
@Tag(name = "Wallet", description = "Wallet management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class WalletController {

    private final WalletService walletService;
    private final com.minibkash.service.TransactionLimitService limitService;

    @GetMapping
    @Operation(summary = "Get wallet", description = "Returns the authenticated user's wallet with balance")
    public ResponseEntity<WalletResponse> getWallet(@AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(walletService.getWalletByUserId(UUID.fromString(userId)));
    }

    @GetMapping("/limits")
    @Operation(summary = "Get transaction limits", description = "Returns the authenticated user's transaction limits")
    public ResponseEntity<com.minibkash.dto.response.TransactionLimitResponse> getLimits(
            @AuthenticationPrincipal String userId) {
        com.minibkash.entity.TransactionLimit limit = limitService.getLimitByUserId(UUID.fromString(userId));
        return ResponseEntity.ok(com.minibkash.dto.response.TransactionLimitResponse.builder()
                .userId(limit.getUser().getId())
                .dailyLimit(limit.getDailyLimit())
                .perTransactionLimit(limit.getPerTransactionLimit())
                .monthlyLimit(limit.getMonthlyLimit())
                .build());
    }
}
