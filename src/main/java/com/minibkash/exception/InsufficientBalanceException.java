package com.minibkash.exception;

public class InsufficientBalanceException extends BusinessException {
    public InsufficientBalanceException() {
        super("INSUFFICIENT_BALANCE", "Insufficient wallet balance for this transaction");
    }
}
