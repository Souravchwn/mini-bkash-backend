package com.minibkash.service;

import com.minibkash.entity.EntryType;
import com.minibkash.entity.TransactionLimit;
import com.minibkash.entity.User;
import com.minibkash.exception.BusinessException;
import com.minibkash.exception.ResourceNotFoundException;
import com.minibkash.repository.LedgerEntryRepository;
import com.minibkash.repository.TransactionLimitRepository;
import com.minibkash.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionLimitService {

    private final TransactionLimitRepository limitRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public TransactionLimit getLimitByUserId(UUID userId) {
        return limitRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultLimit(userId));
    }

    @Transactional
    public TransactionLimit createDefaultLimit(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        TransactionLimit limit = TransactionLimit.builder()
                .user(user)
                .dailyLimit(new BigDecimal("50000.00"))
                .perTransactionLimit(new BigDecimal("10000.00"))
                .monthlyLimit(new BigDecimal("500000.00"))
                .build();

        return limitRepository.save(limit);
    }

    @Transactional
    public TransactionLimit updateLimit(UUID userId, BigDecimal dailyLimit, 
                                       BigDecimal perTransactionLimit, BigDecimal monthlyLimit) {
        TransactionLimit limit = getLimitByUserId(userId);
        
        if (dailyLimit != null && dailyLimit.compareTo(BigDecimal.ZERO) > 0) {
            limit.setDailyLimit(dailyLimit);
        }
        if (perTransactionLimit != null && perTransactionLimit.compareTo(BigDecimal.ZERO) > 0) {
            limit.setPerTransactionLimit(perTransactionLimit);
        }
        if (monthlyLimit != null && monthlyLimit.compareTo(BigDecimal.ZERO) > 0) {
            limit.setMonthlyLimit(monthlyLimit);
        }

        return limitRepository.save(limit);
    }

    @Transactional(readOnly = true)
    public void validateTransactionLimit(UUID userId, UUID walletId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("INVALID_AMOUNT", "Transaction amount must be positive");
        }

        TransactionLimit limit = getLimitByUserId(userId);

        // Check per-transaction limit
        if (amount.compareTo(limit.getPerTransactionLimit()) > 0) {
            throw new BusinessException("LIMIT_EXCEEDED", 
                "Transaction amount " + amount + " exceeds per-transaction limit of " + limit.getPerTransactionLimit());
        }

        // Check daily limit
        BigDecimal dailyTotal = getDailyDebitTotal(walletId);
        if (dailyTotal.add(amount).compareTo(limit.getDailyLimit()) > 0) {
            throw new BusinessException("LIMIT_EXCEEDED", 
                "Transaction would exceed daily limit. Used: " + dailyTotal + ", Limit: " + limit.getDailyLimit());
        }

        // Check monthly limit
        BigDecimal monthlyTotal = getMonthlyDebitTotal(walletId);
        if (monthlyTotal.add(amount).compareTo(limit.getMonthlyLimit()) > 0) {
            throw new BusinessException("LIMIT_EXCEEDED", 
                "Transaction would exceed monthly limit. Used: " + monthlyTotal + ", Limit: " + limit.getMonthlyLimit());
        }
    }

    @Transactional(readOnly = true)
    public BigDecimal getDailyDebitTotal(UUID walletId) {
        LocalDateTime startOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime endOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        return ledgerEntryRepository.sumDebitsByWalletAndDateRange(walletId, startOfDay, endOfDay)
                .orElse(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public BigDecimal getMonthlyDebitTotal(UUID walletId) {
        LocalDateTime startOfMonth = LocalDateTime.of(LocalDate.now().withDayOfMonth(1), LocalTime.MIN);
        LocalDateTime endOfMonth = LocalDateTime.of(
                LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()), LocalTime.MAX);

        return ledgerEntryRepository.sumDebitsByWalletAndDateRange(walletId, startOfMonth, endOfMonth)
                .orElse(BigDecimal.ZERO);
    }
}
