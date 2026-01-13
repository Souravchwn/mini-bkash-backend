package com.minibkash.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLimitRequest {
    @DecimalMin(value = "0.01", message = "Daily limit must be greater than 0")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal dailyLimit;

    @DecimalMin(value = "0.01", message = "Per transaction limit must be greater than 0")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal perTransactionLimit;

    @DecimalMin(value = "0.01", message = "Monthly limit must be greater than 0")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal monthlyLimit;
}
