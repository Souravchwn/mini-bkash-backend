package com.minibkash.repository;

import com.minibkash.entity.TransactionLimit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionLimitRepository extends JpaRepository<TransactionLimit, UUID> {
    Optional<TransactionLimit> findByUserId(UUID userId);
}
