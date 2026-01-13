package com.minibkash.dto.response;

import com.minibkash.entity.EntryType;
import com.minibkash.entity.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {
    private UUID id;
    private UUID walletId;
    private BigDecimal amount;
    private EntryType type;
    private TransactionType transactionType;
    private String referenceId;
    private String description;
    private LocalDateTime createdAt;
}
