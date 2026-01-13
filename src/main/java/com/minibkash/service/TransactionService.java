package com.minibkash.service;

import com.minibkash.dto.request.TopUpRequest;
import com.minibkash.dto.request.TransferRequest;
import com.minibkash.dto.response.TransactionResponse;
import com.minibkash.entity.*;
import com.minibkash.exception.BusinessException;
import com.minibkash.exception.InsufficientBalanceException;
import com.minibkash.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final WalletService walletService;
    private final LedgerService ledgerService;
    private final WalletRepository walletRepository;
    private final TransactionLimitService limitService;
    private final AuditService auditService;

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public TransactionResponse topUp(UUID userId, TopUpRequest request) {
        // Idempotency check - return existing transaction if reference exists
        Optional<LedgerEntry> existing = ledgerService.findByReferenceId(request.getReferenceId());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Wallet wallet = walletService.getWalletEntityByUserId(userId);

        LedgerEntry entry = ledgerService.createEntry(
                wallet,
                request.getAmount(),
                EntryType.CREDIT,
                TransactionType.TOPUP,
                request.getReferenceId(),
                request.getDescription()
        );

        // Audit log
        Map<String, Object> details = new HashMap<>();
        details.put("amount", request.getAmount());
        details.put("referenceId", request.getReferenceId());
        details.put("walletId", wallet.getId());
        auditService.logUserAction(userId, "TOPUP", "TRANSACTION", entry.getId().toString(), null, details);

        log.info("Top-up completed: userId={}, amount={}, refId={}", userId, request.getAmount(), request.getReferenceId());
        return toResponse(entry);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public TransactionResponse withdraw(UUID userId, com.minibkash.dto.request.WithdrawalRequest request) {
        // Idempotency check
        Optional<LedgerEntry> existing = ledgerService.findByReferenceId(request.getReferenceId());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Wallet wallet = walletService.getWalletEntityByUserId(userId);

        // Check transaction limits
        limitService.validateTransactionLimit(userId, wallet.getId(), request.getAmount());

        // Check balance
        BigDecimal balance = walletRepository.calculateBalance(wallet.getId());
        if (balance.compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException();
        }

        // Create debit entry
        LedgerEntry entry = ledgerService.createEntry(
                wallet,
                request.getAmount(),
                EntryType.DEBIT,
                TransactionType.WITHDRAWAL,
                request.getReferenceId(),
                "Withdrawal to: " + request.getBankAccount()
        );

        // Audit log
        Map<String, Object> details = new HashMap<>();
        details.put("amount", request.getAmount());
        details.put("referenceId", request.getReferenceId());
        details.put("bankAccount", request.getBankAccount());
        details.put("walletId", wallet.getId());
        auditService.logUserAction(userId, "WITHDRAWAL", "TRANSACTION", entry.getId().toString(), null, details);

        log.info("Withdrawal completed: userId={}, amount={}, refId={}", userId, request.getAmount(), request.getReferenceId());
        return toResponse(entry);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public TransactionResponse transfer(UUID senderUserId, TransferRequest request) {
        // Idempotency check
        Optional<LedgerEntry> existing = ledgerService.findByReferenceId(request.getReferenceId());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Wallet senderWallet = walletService.getWalletEntityByUserId(senderUserId);
        Wallet recipientWallet = walletService.getWalletById(request.getRecipientWalletId());

        // Check transaction limits
        limitService.validateTransactionLimit(senderUserId, senderWallet.getId(), request.getAmount());

        // Validate not transferring to self
        if (senderWallet.getId().equals(recipientWallet.getId())) {
            throw new BusinessException("INVALID_TRANSFER", "Cannot transfer to your own wallet");
        }

        // Check balance
        BigDecimal senderBalance = walletRepository.calculateBalance(senderWallet.getId());
        if (senderBalance.compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException();
        }

        // Create debit entry for sender
        LedgerEntry debitEntry = ledgerService.createEntry(
                senderWallet,
                request.getAmount(),
                EntryType.DEBIT,
                TransactionType.TRANSFER,
                request.getReferenceId(),
                "Transfer to wallet: " + recipientWallet.getId()
        );

        // Create credit entry for recipient
        ledgerService.createEntry(
                recipientWallet,
                request.getAmount(),
                EntryType.CREDIT,
                TransactionType.TRANSFER,
                request.getReferenceId() + "-credit",
                "Transfer from wallet: " + senderWallet.getId()
        );

        log.info("Transfer completed: from={}, to={}, amount={}, refId={}",
                senderWallet.getId(), recipientWallet.getId(), request.getAmount(), request.getReferenceId());

        // Audit log
        Map<String, Object> details = new HashMap<>();
        details.put("amount", request.getAmount());
        details.put("referenceId", request.getReferenceId());
        details.put("senderWalletId", senderWallet.getId());
        details.put("recipientWalletId", recipientWallet.getId());
        auditService.logUserAction(senderUserId, "TRANSFER_SENT", "TRANSACTION", debitEntry.getId().toString(), null, details);

        return toResponse(debitEntry);
    }

    private TransactionResponse toResponse(LedgerEntry entry) {
        return TransactionResponse.builder()
                .id(entry.getId())
                .walletId(entry.getWallet().getId())
                .amount(entry.getAmount())
                .type(entry.getType())
                .transactionType(entry.getTransactionType())
                .referenceId(entry.getReferenceId())
                .description(entry.getDescription())
                .createdAt(entry.getCreatedAt())
                .build();
    }
}
