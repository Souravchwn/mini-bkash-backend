package com.minibkash.exception;

public class DuplicateResourceException extends BusinessException {
    public DuplicateResourceException(String resource) {
        super("DUPLICATE", resource + " already exists");
    }
}
