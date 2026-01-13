package com.minibkash.repository;

import com.minibkash.entity.LedgerEntry;
import com.minibkash.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    Optional<LedgerEntry> findByReferenceId(String referenceId);
    boolean existsByReferenceId(String referenceId);

    Page<LedgerEntry> findByWalletIdOrderByCreatedAtDesc(UUID walletId, Pageable pageable);

    @Query("SELECT le FROM LedgerEntry le WHERE le.wallet.id = :walletId " +
           "AND (:transactionType IS NULL OR le.transactionType = :transactionType) " +
           "AND (:startDate IS NULL OR le.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR le.createdAt <= :endDate) " +
           "ORDER BY le.createdAt DESC")
    Page<LedgerEntry> findByWalletIdWithFilters(
            @Param("walletId") UUID walletId,
            @Param("transactionType") TransactionType transactionType,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    @Query("SELECT COALESCE(SUM(le.amount), 0) FROM LedgerEntry le " +
           "WHERE le.wallet.id = :walletId " +
           "AND le.type = 'DEBIT' " +
           "AND le.createdAt >= :startDate " +
           "AND le.createdAt <= :endDate")
    Optional<BigDecimal> sumDebitsByWalletAndDateRange(
            @Param("walletId") UUID walletId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
