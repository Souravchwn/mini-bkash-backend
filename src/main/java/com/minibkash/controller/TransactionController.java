package com.minibkash.controller;

import com.minibkash.dto.request.TopUpRequest;
import com.minibkash.dto.request.TransferRequest;
import com.minibkash.dto.response.PagedResponse;
import com.minibkash.dto.response.TransactionResponse;
import com.minibkash.entity.TransactionType;
import com.minibkash.service.LedgerService;
import com.minibkash.service.TransactionService;
import com.minibkash.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Transaction endpoints")
@SecurityRequirement(name = "bearerAuth")
public class TransactionController {

    private final TransactionService transactionService;
    private final LedgerService ledgerService;
    private final WalletService walletService;

    @PostMapping("/topup")
    @Operation(summary = "Top up wallet", description = "Add money to the authenticated user's wallet")
    public ResponseEntity<TransactionResponse> topUp(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody TopUpRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.topUp(UUID.fromString(userId), request));
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transfer money", description = "Transfer money to another wallet")
    public ResponseEntity<TransactionResponse> transfer(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody TransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.transfer(UUID.fromString(userId), request));
    }

    @PostMapping("/withdraw")
    @Operation(summary = "Withdraw money", description = "Withdraw money from wallet to bank account")
    public ResponseEntity<TransactionResponse> withdraw(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody com.minibkash.dto.request.WithdrawalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(transactionService.withdraw(UUID.fromString(userId), request));
    }

    @GetMapping("/history")
    @Operation(summary = "Get transaction history", description = "Returns paginated transaction history")
    public ResponseEntity<PagedResponse<TransactionResponse>> getHistory(
            @AuthenticationPrincipal String userId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        UUID walletId = walletService.getWalletEntityByUserId(UUID.fromString(userId)).getId();
        return ResponseEntity.ok(ledgerService.getTransactionHistory(walletId, type, startDate, endDate, page, size));
    }
}
