package com.minibkash.service;

import com.minibkash.dto.response.PagedResponse;
import com.minibkash.dto.response.TransactionResponse;
import com.minibkash.entity.*;
import com.minibkash.exception.DuplicateResourceException;
import com.minibkash.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LedgerService {

    private final LedgerEntryRepository ledgerEntryRepository;

    @Transactional
    public LedgerEntry createEntry(Wallet wallet, BigDecimal amount, EntryType type,
                                   TransactionType transactionType, String referenceId, String description) {
        if (ledgerEntryRepository.existsByReferenceId(referenceId)) {
            throw new DuplicateResourceException("Transaction with reference ID");
        }

        LedgerEntry entry = LedgerEntry.builder()
                .wallet(wallet)
                .amount(amount)
                .type(type)
                .transactionType(transactionType)
                .referenceId(referenceId)
                .description(description)
                .build();

        return ledgerEntryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public Optional<LedgerEntry> findByReferenceId(String referenceId) {
        return ledgerEntryRepository.findByReferenceId(referenceId);
    }

    @Transactional(readOnly = true)
    public boolean existsByReferenceId(String referenceId) {
        return ledgerEntryRepository.existsByReferenceId(referenceId);
    }

    @Transactional(readOnly = true)
    public PagedResponse<TransactionResponse> getTransactionHistory(UUID walletId, TransactionType transactionType,
                                                                     LocalDateTime startDate, LocalDateTime endDate,
                                                                     int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<LedgerEntry> entries = ledgerEntryRepository.findByWalletIdWithFilters(
                walletId, transactionType, startDate, endDate, pageable);

        return PagedResponse.<TransactionResponse>builder()
                .content(entries.getContent().stream()
                        .map(this::toTransactionResponse)
                        .collect(Collectors.toList()))
                .page(entries.getNumber())
                .size(entries.getSize())
                .totalElements(entries.getTotalElements())
                .totalPages(entries.getTotalPages())
                .last(entries.isLast())
                .build();
    }

    private TransactionResponse toTransactionResponse(LedgerEntry entry) {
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
